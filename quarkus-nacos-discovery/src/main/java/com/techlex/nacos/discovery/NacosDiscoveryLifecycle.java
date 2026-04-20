package com.techlex.nacos.discovery;

import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;

import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

@Singleton
public class NacosDiscoveryLifecycle {

    @Inject
    NacosDiscoveryClient client;

    void onStart(@Observes StartupEvent event) {
        client.register();
    }

    void onStop(@Observes ShutdownEvent event) {
        client.deregister();
    }
}
