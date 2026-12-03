package com.wsyska.kmichalak.routegenerator.config;

import com.wsyska.kmichalak.routegenerator.route.RoutingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RoutingProperties.class)
public class RoutingConfig {
}
