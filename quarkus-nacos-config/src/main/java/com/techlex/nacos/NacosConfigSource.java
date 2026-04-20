package com.techlex.nacos;

import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.listener.AbstractListener;
import com.alibaba.nacos.api.exception.NacosException;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.eclipse.microprofile.config.ConfigProvider;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author kl : http://kailing.pub
 * @version 1.0
 * @date 2020/9/18
 */
public class NacosConfigSource implements ConfigSource {
    private static final String NAME_FORMAT = "NacosConfigSource[%s]";
    private final String dataId;
    private final String group;
    private final NacosConfig.Type type;
    private final int timeoutMs;
    private final ConfigService configService;
    private final int ordinal;
    private final Map<String, String> configMap = new ConcurrentHashMap<>();

    NacosConfigSource(ConfigService configService, NacosConfig nacosConfig) {
        this(
                configService,
                resolveDataId(nacosConfig),
                nacosConfig.config().group(),
                nacosConfig.config().type(),
                nacosConfig.config().timeoutMs(),
                nacosConfig.config().ordinal()
        );
    }

    public NacosConfigSource(ConfigService configService,
                             String dataId,
                             String group,
                             NacosConfig.Type type,
                             int timeoutMs,
                             int ordinal) {
        this.dataId = dataId;
        this.group = group;
        this.type = type;
        this.timeoutMs = timeoutMs;
        this.configService = configService;
        this.ordinal = ordinal;
        this.configMap.putAll(this.initNacosConfig());
        this.startConfigListener();
    }

    /**
     * 配置监听
     */
    private void startConfigListener() {
        try {
            configService.addListener(dataId, group, new AbstractListener() {
                @Override
                public void receiveConfigInfo(String configInfo) {
                    configMap.putAll(NacosUtils.stringToMap(configInfo, type));
                }
            });
        } catch (NacosException e) {
            e.printStackTrace();
        }
    }

    @Override
    public int getOrdinal() {
        return ordinal;
    }

    private Map<String, String> initNacosConfig() {
        try {
            String context = configService.getConfig(dataId, group, timeoutMs);
            return NacosUtils.stringToMap(context, type);
        } catch (NacosException e) {
            e.printStackTrace();
        }
        return new HashMap<>();
    }

    @Override
    public Map<String, String> getProperties() {
        return configMap;
    }

    @Override
    public java.util.Set<String> getPropertyNames() {
        return configMap.keySet();
    }

    @Override
    public String getValue(String propertyName) {
        return configMap.get(propertyName);
    }

    @Override
    public String getName() {
        return String.format(NAME_FORMAT, dataId);
    }

    private static String resolveDataId(NacosConfig nacosConfig) {
        String configured = nacosConfig.config().dataId().orElse(null);
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        return ConfigProvider.getConfig().getOptionalValue("quarkus.application.name", String.class)
                .orElse("application");
    }
}
