package com.wsyska.kmichalak.routegenerator.routing;

import java.util.Map;
import java.util.Set;

public enum Surface {
    PAVED, UNPAVED, UNKNOWN;

    private static final Set<String> PAVED_VALUES = Set.of(
            "paved", "asphalt", "chipseal", "concrete", "concrete:plates", "concrete:lanes",
            "paving_stones", "sett", "unhewn_cobblestone", "cobblestone", "metal", "wood");

    private static final Set<String> UNPAVED_VALUES = Set.of(
            "unpaved", "compacted", "fine_gravel", "gravel", "pebblestone", "rock", "ground", "dirt",
            "earth", "grass", "grass_paver", "mud", "sand", "woodchips", "snow", "ice");

    private static final Set<String> PAVED_HIGHWAYS = Set.of(
            "motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link",
            "secondary", "secondary_link", "tertiary", "tertiary_link");

    public static Surface of(Map<String, String> tags) {
        String surface = tags.get("surface");
        if (surface != null) {
            if (PAVED_VALUES.contains(surface)) {
                return PAVED;
            }
            if (UNPAVED_VALUES.contains(surface)) {
                return UNPAVED;
            }
            return UNKNOWN;
        }
        String highway = tags.get("highway");
        if (highway != null && PAVED_HIGHWAYS.contains(highway)) {
            return PAVED;
        }
        if ("track".equals(highway)) {
            return "grade1".equals(tags.get("tracktype")) ? PAVED : UNPAVED;
        }
        return UNKNOWN;
    }
}
