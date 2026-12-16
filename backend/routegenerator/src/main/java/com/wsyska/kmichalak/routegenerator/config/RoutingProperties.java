package com.wsyska.kmichalak.routegenerator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("routing")
public record RoutingProperties(
        @DefaultValue("data/swietokrzyskie-latest.osm.pbf") String pbf,
        @DefaultValue("500") double snapRadiusM,
        @DefaultValue("3") int variants,
        @DefaultValue("6") int candidates,
        @DefaultValue("") String profilesDir) {
}
