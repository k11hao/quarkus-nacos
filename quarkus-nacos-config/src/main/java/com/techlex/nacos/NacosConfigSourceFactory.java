package com.techlex.nacos;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.exception.NacosException;
import io.smallrye.config.ConfigSourceContext;
import io.smallrye.config.ConfigSourceFactory;
import org.eclipse.microprofile.config.spi.ConfigSource;

import java.util.List;
import java.util.Properties;

public final class NacosConfigSourceFactory implements ConfigSourceFactory {

    private static final String SYSTEM_SERVER_ADDR = "nacos.serverAddr";

    @Override
    public Iterable<ConfigSource> getConfigSources(ConfigSourceContext context) {
        boolean enabled = getBoolean(context, "quarkus.nacos.config.enabled", false);
        if (!enabled) {
            return List.of();
        }

        String serverAddr = System.getProperty(SYSTEM_SERVER_ADDR);
        if (serverAddr == null || serverAddr.isEmpty()) {
            serverAddr = getString(context, "quarkus.nacos.server-addr", null);
            if (serverAddr == null || serverAddr.isEmpty()) {
                serverAddr = getString(context, "quarkus.nacos.serverAddr", "127.0.0.1:8848");
            }
        }

        String dataId = getString(context, "quarkus.nacos.config.data-id", null);
        if (dataId == null || dataId.isEmpty()) {
            dataId = getString(context, "quarkus.application.name", "application");
        }

        String group = getString(context, "quarkus.nacos.config.group", "DEFAULT_GROUP");
        String typeStr = getString(context, "quarkus.nacos.config.type", "properties");
        NacosConfig.Type type = "yaml".equalsIgnoreCase(typeStr) ? NacosConfig.Type.yaml : NacosConfig.Type.properties;
        int timeoutMs = getInt(context, "quarkus.nacos.config.timeout-ms", 200);
        int ordinal = getInt(context, "quarkus.nacos.config.ordinal", 500);

        Properties properties = new Properties();
        properties.setProperty(PropertyKeyConst.SERVER_ADDR, serverAddr);
        putIfPresent(properties, "namespace", getString(context, "quarkus.nacos.namespace", null));
        putIfPresent(properties, "username", getString(context, "quarkus.nacos.username", null));
        putIfPresent(properties, "password", getString(context, "quarkus.nacos.password", null));

        try {
            ConfigService configService = NacosFactory.createConfigService(properties);
            return List.of(new NacosConfigSource(configService, dataId, group, type, timeoutMs, ordinal));
        } catch (NacosException e) {
            return List.of();
        }
    }

    private static String getString(ConfigSourceContext context, String key, String defaultValue) {
        var value = context.getValue(key);
        if (value == null) {
            return defaultValue;
        }
        String raw = value.getValue();
        if (raw == null || raw.isEmpty()) {
            return defaultValue;
        }
        return raw;
    }

    private static boolean getBoolean(ConfigSourceContext context, String key, boolean defaultValue) {
        String raw = getString(context, key, null);
        if (raw == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(raw);
    }

    private static int getInt(ConfigSourceContext context, String key, int defaultValue) {
        String raw = getString(context, key, null);
        if (raw == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw);
        } catch (RuntimeException e) {
            return defaultValue;
        }
    }

    private static void putIfPresent(Properties properties, String key, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        properties.setProperty(key, value);
    }
}

