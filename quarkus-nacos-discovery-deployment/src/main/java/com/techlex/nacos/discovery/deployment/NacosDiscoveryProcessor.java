package com.techlex.nacos.discovery.deployment;

import com.techlex.nacos.discovery.NacosDiscoveryClient;
import com.techlex.nacos.discovery.NacosDiscoveryLifecycle;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.ExtensionSslNativeSupportBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;

public class NacosDiscoveryProcessor {

    private static final String FEATURE = "nacosDiscovery";

    @BuildStep
    public void feature(BuildProducer<FeatureBuildItem> feature) {
        feature.produce(new FeatureBuildItem(FEATURE));
    }

    @BuildStep
    public void enableSsl(BuildProducer<ExtensionSslNativeSupportBuildItem> extensionSslNativeSupport) {
        extensionSslNativeSupport.produce(new ExtensionSslNativeSupportBuildItem(FEATURE));
    }

    @BuildStep
    AdditionalBeanBuildItem additionalBeans() {
        return AdditionalBeanBuildItem.builder()
                .addBeanClasses(NacosDiscoveryLifecycle.class, NacosDiscoveryClient.class)
                .setUnremovable()
                .build();
    }
}
