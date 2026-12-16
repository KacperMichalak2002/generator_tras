package com.wsyska.kmichalak.routegenerator.routing;

import java.util.Map;
import java.util.Set;

public enum RoadType {
    CYCLEWAY("cycleway"),
    BIKE_LANE("bike_lane"),
    MAIN("main"),
    LOCAL("local"),
    TRACK("track"),
    PATH("path");

    private static final Set<String> MAIN_HIGHWAYS = Set.of(
            "motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link",
            "secondary", "secondary_link");
    private static final Set<String> LOCAL_HIGHWAYS = Set.of(
            "tertiary", "tertiary_link", "unclassified", "residential", "living_street", "service", "road");
    private static final Set<String> SHARED_PATHS = Set.of("path", "footway", "bridleway", "pedestrian");
    private static final Set<String> BIKE_LANES = Set.of("lane", "track", "opposite_lane", "opposite_track");

    private final String code;

    RoadType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static RoadType of(Map<String, String> tags) {
        String highway = tags.get("highway");
        if ("cycleway".equals(highway)
                || (highway != null && SHARED_PATHS.contains(highway) && "designated".equals(tags.get("bicycle")))) {
            return CYCLEWAY;
        }
        boolean main = highway != null && MAIN_HIGHWAYS.contains(highway);
        boolean local = highway != null && LOCAL_HIGHWAYS.contains(highway);
        if ((main || local) && tags.get("cycleway") != null && BIKE_LANES.contains(tags.get("cycleway"))) {
            return BIKE_LANE;
        }
        if (main) {
            return MAIN;
        }
        if (local) {
            return LOCAL;
        }
        return "track".equals(highway) ? TRACK : PATH;
    }
}
