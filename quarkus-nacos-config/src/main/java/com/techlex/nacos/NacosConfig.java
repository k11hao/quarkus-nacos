package com.techlex.nacos;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

import java.util.Optional;

/**
 * @author kl : http://kailing.pub
 * @version 1.0
 * @date 2020/9/18
 */
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
@ConfigMapping(prefix = "quarkus.nacos")
public interface NacosConfig {

    Optional<String> serverAddr();

    Optional<String> namespace();

    Optional<String> username();

    Optional<String> password();

    Config config();

    interface Config {
        @WithDefault("false")
        boolean enabled();

        Optional<String> dataId();

        @WithDefault("DEFAULT_GROUP")
        String group();

        @WithDefault("properties")
        Type type();

        @WithDefault("200")
        int timeoutMs();

        @WithDefault("500")
        int ordinal();
    }

    enum Type {
        properties,
        yaml
    }
}
