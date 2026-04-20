package com.techlex.nacos.discovery;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.pojo.Instance;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;

import jakarta.inject.Singleton;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.*;

@Singleton
public class NacosDiscoveryClient {

    private static final Logger log = Logger.getLogger(NacosDiscoveryClient.class);

    private static final String SYSTEM_SERVER_ADDR = "nacos.serverAddr";

    private volatile NamingService namingService;
    private volatile boolean registered;

    public void register() {
        if (!isEnabled()) {
            return;
        }
        if (registered) {
            return;
        }

        String serviceName = getRequired("quarkus.nacos.discovery.service-name");
        if (serviceName == null || serviceName.isEmpty()) {
            log.warn("quarkus.nacos.discovery.service-name 未配置，跳过注册");
            return;
        }

        String group = getOrDefault("quarkus.nacos.discovery.group", "DEFAULT_GROUP");
        String clusterName = getOptional("quarkus.nacos.discovery.cluster-name")
                .or(() -> getOptional("quarkus.nacos.discovery.cluster"))
                .or(() -> getOptional("quarkus.nacos.discovery.clusterName"))
                .orElse(null);
        String ip = resolveIp();
        int port = resolvePort();
        boolean ephemeral = getOptional("quarkus.nacos.discovery.ephemeral")
                .map(Boolean::parseBoolean)
                .orElse(true);
        double weight = getOptional("quarkus.nacos.discovery.weight")
                .map(NacosDiscoveryClient::parseDouble)
                .orElse(1.0d);
        Map<String, String> metadata = parseMetadata(getOptional("quarkus.nacos.discovery.metadata").orElse(null));

        try {
            NamingService naming = getNamingService();
            Instance instance = new Instance();
            instance.setIp(ip);
            instance.setPort(port);
            instance.setEphemeral(ephemeral);
            instance.setWeight(weight);
            if (clusterName != null && !clusterName.isEmpty()) {
                instance.setClusterName(clusterName);
            }
            if (!metadata.isEmpty()) {
                instance.setMetadata(metadata);
            }
            naming.registerInstance(serviceName, group, instance);
            registered = true;
            log.infof("nacos discovery 注册成功: service=%s group=%s ip=%s port=%s cluster=%s", serviceName, group, ip, port,
                    clusterName);
        } catch (NacosException e) {
            log.warn("nacos discovery 注册失败", e);
        }
    }

    public void deregister() {
        if (!isEnabled()) {
            return;
        }
        if (!registered) {
            return;
        }

        String serviceName = getRequired("quarkus.nacos.discovery.service-name");
        if (serviceName == null || serviceName.isEmpty()) {
            return;
        }

        String group = getOrDefault("quarkus.nacos.discovery.group", "DEFAULT_GROUP");
        String clusterName = getOptional("quarkus.nacos.discovery.cluster-name")
                .or(() -> getOptional("quarkus.nacos.discovery.cluster"))
                .or(() -> getOptional("quarkus.nacos.discovery.clusterName"))
                .orElse(null);
        String ip = resolveIp();
        int port = resolvePort();
        boolean ephemeral = getOptional("quarkus.nacos.discovery.ephemeral")
                .map(Boolean::parseBoolean)
                .orElse(true);

        try {
            NamingService naming = getNamingService();
            Instance instance = new Instance();
            instance.setIp(ip);
            instance.setPort(port);
            instance.setEphemeral(ephemeral);
            if (clusterName != null && !clusterName.isEmpty()) {
                instance.setClusterName(clusterName);
            }
            naming.deregisterInstance(serviceName, group, instance);
            registered = false;
            log.infof("nacos discovery 注销成功: service=%s group=%s ip=%s port=%s cluster=%s", serviceName, group, ip, port,
                    clusterName);
        } catch (NacosException e) {
            log.warn("nacos discovery 注销失败", e);
        }
    }

    public boolean isEnabled() {
        Config config = ConfigProvider.getConfig();
        Optional<Boolean> enabled = config.getOptionalValue("quarkus.nacos.discovery.enabled", Boolean.class);
        return enabled.orElse(false);
    }

    private NamingService getNamingService() throws NacosException {
        NamingService existing = namingService;
        if (existing != null) {
            return existing;
        }

        synchronized (this) {
            if (namingService != null) {
                return namingService;
            }
            Properties properties = new Properties();
            properties.setProperty(PropertyKeyConst.SERVER_ADDR, resolveServerAddr());
            getOptional("quarkus.nacos.namespace").ifPresent(v -> properties.setProperty("namespace", v));
            getOptional("quarkus.nacos.username").ifPresent(v -> properties.setProperty("username", v));
            getOptional("quarkus.nacos.password").ifPresent(v -> properties.setProperty("password", v));
            namingService = NacosFactory.createNamingService(properties);
            return namingService;
        }
    }

    private String resolveServerAddr() {
        String serverAddr = System.getProperty(SYSTEM_SERVER_ADDR);
        if (serverAddr != null && !serverAddr.isEmpty()) {
            return serverAddr;
        }
        return getOrDefault("quarkus.nacos.discovery.server-addr", "127.0.0.1:8848");
    }

    private String resolveIp() {
        String configured = getOptional("quarkus.nacos.discovery.ip").orElse(null);
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        try {
            return getLocalIpAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    /**
     * 获取本机真实IP（排除127.0.0.1）
     */
    public static String getLocalIpAddress() throws SocketException {
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();

        while (interfaces.hasMoreElements()) {
            NetworkInterface iface = interfaces.nextElement();
            // 过滤：虚拟网卡、回环、关闭的网卡
            if (iface.isLoopback() || iface.isVirtual() || !iface.isUp()) {
                continue;
            }

            Enumeration<InetAddress> addresses = iface.getInetAddresses();
            while (addresses.hasMoreElements()) {
                InetAddress addr = addresses.nextElement();
                String ip = addr.getHostAddress();

                // 过滤IPv6，只取IPv4
                if (!ip.contains(":") && !"127.0.0.1".equals(ip)) {
                    return ip;
                }
            }
        }
        return "127.0.0.1";
    }

    private int resolvePort() {
        Config config = ConfigProvider.getConfig();
        return config.getOptionalValue("quarkus.nacos.discovery.port", Integer.class).orElse(8080);
    }

    private Optional<String> getOptional(String name) {
        return ConfigProvider.getConfig().getOptionalValue(name, String.class);
    }

    private String getOrDefault(String name, String defaultValue) {
        return getOptional(name).orElse(defaultValue);
    }

    private String getRequired(String name) {
        return getOptional(name).orElse(null);
    }

    private static double parseDouble(String raw) {
        if (raw == null || raw.isEmpty()) {
            return 1.0d;
        }
        try {
            return Double.parseDouble(raw);
        } catch (RuntimeException e) {
            return 1.0d;
        }
    }

    private static Map<String, String> parseMetadata(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<String, String> map = new HashMap<>();
        String[] pairs = raw.split(",");
        for (String pair : pairs) {
            if (pair == null) {
                continue;
            }
            String p = pair.trim();
            if (p.isEmpty()) {
                continue;
            }
            int idx = p.indexOf('=');
            if (idx <= 0) {
                map.put(p, "");
                continue;
            }
            String k = p.substring(0, idx).trim();
            String v = p.substring(idx + 1).trim();
            if (!k.isEmpty()) {
                map.put(k, v);
            }
        }
        return map;
    }
    public Instance getOneHealthyInstance(String serviceName) {
        try {
            NamingService naming = getNamingService();
            return naming.selectOneHealthyInstance(serviceName);
        } catch (NacosException e) {
            throw new RuntimeException("获取服务实例失败: " + serviceName, e);
        }
    }
}
