package com.techlex.nacos.discovery;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

import java.util.Optional;

@ConfigRoot(phase = ConfigPhase.RUN_TIME)
@ConfigMapping(prefix = "quarkus.nacos.discovery")
public interface NacosDiscoveryConfig {

    @WithDefault("false")
    boolean enabled();

    @WithDefault("127.0.0.1:8848")
    String serverAddr();

    Optional<String> serviceName();

    @WithDefault("DEFAULT_GROUP")
    String group();

    Optional<String> clusterName();

    Optional<String> ip();

    @WithDefault("8080")
    int port();

    @WithDefault("true")
    boolean ephemeral();

    @WithDefault("1.0")
    double weight();

    Optional<String> metadata();
}
