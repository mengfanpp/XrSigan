package com.appsbj.starter.cms.config;

import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;

/**
 * 门户承接 {@code /} 时，移除 starter-lib 中的 {@code RootRedirectController}，避免路由冲突。
 */
@Configuration
@ConditionalOnCmsEnabled
@ConditionalOnProperty(prefix = "app.portal", name = "serves-home", havingValue = "true")
public class PortalRootConfiguration {

    private static final String ROOT_REDIRECT_BEAN = "rootRedirectController";

    @Bean
    public static RootRedirectDisabler rootRedirectDisabler() {
        return new RootRedirectDisabler();
    }

    static final class RootRedirectDisabler implements org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor, PriorityOrdered {

        @Override
        public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry) {
            if (registry.containsBeanDefinition(ROOT_REDIRECT_BEAN)) {
                registry.removeBeanDefinition(ROOT_REDIRECT_BEAN);
            }
        }

        @Override
        public void postProcessBeanFactory(org.springframework.beans.factory.config.ConfigurableListableBeanFactory beanFactory) {
            // no-op
        }

        @Override
        public int getOrder() {
            return Ordered.HIGHEST_PRECEDENCE;
        }
    }
}
