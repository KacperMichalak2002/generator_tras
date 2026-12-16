package com.wsyska.kmichalak.routegenerator.profile;

import com.wsyska.kmichalak.routegenerator.osm.Oneway;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record Profile(String id, String name, String vehicle, int order, double minKm, double maxKm,
                      double speedKmh, String onewayVehicle, AccessRule access,
                      Map<String, HighwayRule> highways, Map<String, Double> surfaces,
                      double defaultSurfaceFactor, List<TagRule> rules) {

    public enum Access { ALLOWED, DENIED, UNSPECIFIED }

    public record AccessRule(List<String> keys, Set<String> allow, Set<String> deny) {

        public Access evaluate(Map<String, String> tags) {
            for (String key : keys) {
                String value = tags.get(key);
                if (value == null) {
                    continue;
                }
                if (deny.contains(value)) {
                    return Access.DENIED;
                }
                if (allow.contains(value)) {
                    return Access.ALLOWED;
                }
            }
            return Access.UNSPECIFIED;
        }
    }

    public record HighwayRule(double factor, boolean onlyIfAllowed) {
    }

    public record TagRule(Map<String, Set<String>> when, double factor, boolean forbid) {

        public static final String ANY_VALUE = "*";

        public boolean matches(Map<String, String> tags) {
            return when.entrySet().stream().allMatch(condition -> {
                String value = tags.get(condition.getKey());
                return value != null
                        && (condition.getValue().contains(ANY_VALUE) || condition.getValue().contains(value));
            });
        }
    }

    public boolean allows(Map<String, String> tags, boolean reverse) {
        return Double.isFinite(factor(tags, reverse));
    }

    public double factor(Map<String, String> tags, boolean reverse) {
        String highwayTag = tags.get("highway");
        HighwayRule highway = highwayTag == null ? null : highways.get(highwayTag);
        if (highway == null) {
            return Double.POSITIVE_INFINITY;
        }
        Access decision = access.evaluate(tags);
        if (decision == Access.DENIED || (highway.onlyIfAllowed() && decision != Access.ALLOWED)) {
            return Double.POSITIVE_INFINITY;
        }
        if (!Oneway.of(tags, onewayVehicle).allows(reverse)) {
            return Double.POSITIVE_INFINITY;
        }
        if (rules.stream().anyMatch(rule -> rule.forbid() && rule.matches(tags))) {
            return Double.POSITIVE_INFINITY;
        }
        double ruleFactor = rules.stream()
                .filter(rule -> !rule.forbid() && rule.matches(tags))
                .mapToDouble(TagRule::factor)
                .reduce(1, (a, b) -> a * b);
        String surface = tags.get("surface");
        double surfaceFactor = surface == null
                ? defaultSurfaceFactor
                : surfaces.getOrDefault(surface, defaultSurfaceFactor);
        return highway.factor() * surfaceFactor * ruleFactor;
    }
}
