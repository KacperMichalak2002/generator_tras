package com.wsyska.kmichalak.routegenerator.routing;

import java.util.Map;
import java.util.Set;

public enum SurfaceType {
    ASPHALT("asphalt", Surface.PAVED),
    PAVED("paved", Surface.PAVED),
    GRAVEL("gravel", Surface.UNPAVED),
    DIRT("dirt", Surface.UNPAVED),
    UNKNOWN("unknown", Surface.UNKNOWN);

    private static final Set<String> ASPHALT_VALUES = Set.of("asphalt", "chipseal");
    private static final Set<String> PAVED_VALUES = Set.of(
            "paved", "concrete", "concrete:plates", "concrete:lanes", "paving_stones", "sett",
            "unhewn_cobblestone", "cobblestone", "metal", "wood");
    private static final Set<String> GRAVEL_VALUES = Set.of(
            "unpaved", "compacted", "fine_gravel", "gravel", "pebblestone");
    private static final Set<String> DIRT_VALUES = Set.of(
            "rock", "ground", "dirt", "earth", "grass", "grass_paver", "mud", "sand", "woodchips", "snow", "ice");
    private static final Set<String> PAVED_HIGHWAYS = Set.of(
            "motorway", "motorway_link", "trunk", "trunk_link", "primary", "primary_link",
            "secondary", "secondary_link", "tertiary", "tertiary_link");

    private final String code;
    private final Surface group;

    SurfaceType(String code, Surface group) {
        this.code = code;
        this.group = group;
    }

    public String code() {
        return code;
    }

    public Surface group() {
        return group;
    }

    public static SurfaceType of(Map<String, String> tags) {
        String surface = tags.get("surface");
        if (surface != null) {
            if (ASPHALT_VALUES.contains(surface)) {
                return ASPHALT;
            }
            if (PAVED_VALUES.contains(surface)) {
                return PAVED;
            }
            if (GRAVEL_VALUES.contains(surface)) {
                return GRAVEL;
            }
            if (DIRT_VALUES.contains(surface)) {
                return DIRT;
            }
            return UNKNOWN;
        }
        String highway = tags.get("highway");
        if (highway != null && PAVED_HIGHWAYS.contains(highway)) {
            return ASPHALT;
        }
        if ("track".equals(highway)) {
            String grade = tags.get("tracktype");
            if ("grade1".equals(grade)) {
                return PAVED;
            }
            return "grade2".equals(grade) ? GRAVEL : DIRT;
        }
        return UNKNOWN;
    }
}
