package com.appsbj.sigan.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.info.BuildProperties;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppVersionTest {

    @Test
    void followsBuildVersionWhenNotCustomized() {
        Properties entries = new Properties();
        entries.setProperty("version", "2.2.0");
        AppVersion version = new AppVersion(new StaticListableBeanFactory(
                Map.of("build", new BuildProperties(entries))).getBeanProvider(BuildProperties.class));

        assertEquals("2.2.0", version.display(null));
        assertEquals("2.2.0", version.display(" "));
        assertEquals("2.2.0", version.display("1.0.0"));
        assertEquals("3.0-custom", version.display(" 3.0-custom "));
    }

    @Test
    void fallsBackWithoutBuildInfo() {
        AppVersion version = new AppVersion(
                new StaticListableBeanFactory().getBeanProvider(BuildProperties.class));
        assertEquals(AppVersion.UNKNOWN, version.buildVersion());
    }
}
