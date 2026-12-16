package com.wsyska.kmichalak.routegenerator.profile;

import com.wsyska.kmichalak.routegenerator.osm.RoadFilter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class ProfileValidator {

    public static final Set<String> VEHICLES = Set.of("bike", "motorcycle");

    private ProfileValidator() {
    }

    public static List<String> problems(Profile profile) {
        return problems(profile, RoadFilter.ROUTABLE_HIGHWAYS, RoadFilter.KEPT_TAG_KEYS);
    }

    public static List<String> problems(Profile profile, Set<String> routableHighways, Set<String> keptTags) {
        List<String> problems = new ArrayList<>();
        if (!VEHICLES.contains(profile.vehicle())) {
            problems.add("nieznany pojazd '" + profile.vehicle() + "', dozwolone: " + VEHICLES);
        }
        profile.highways().keySet().stream()
                .filter(highway -> !routableHighways.contains(highway))
                .sorted()
                .forEach(highway -> problems.add("highway=" + highway + " nie jest importowany do grafu"));
        Stream.concat(
                        profile.access().keys().stream(),
                        profile.rules().stream().flatMap(rule -> rule.when().keySet().stream()))
                .distinct()
                .filter(key -> !keptTags.contains(key))
                .sorted()
                .forEach(key -> problems.add("tag " + key + " nie jest zachowywany przy imporcie"));
        if (profile.onewayVehicle() != null && !keptTags.contains("oneway:" + profile.onewayVehicle())) {
            problems.add("tag oneway:" + profile.onewayVehicle() + " nie jest zachowywany przy imporcie");
        }
        return problems;
    }
}
