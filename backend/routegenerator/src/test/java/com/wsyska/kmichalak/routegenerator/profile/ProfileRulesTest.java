package com.wsyska.kmichalak.routegenerator.profile;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileRulesTest {

    private static final List<String> BIKES = List.of("bike_road", "gravel", "mtb");
    private static final List<String> MOTORCYCLES = List.of("moto_road", "moto_offroad");

    @Test
    void bikesNeverUseMotorwaysStepsOrExpressRoads() {
        for (String id : BIKES) {
            Profile p = profile(id);
            forbidden(p, "highway", "motorway");
            forbidden(p, "highway", "motorway_link");
            forbidden(p, "highway", "steps");
            forbidden(p, "highway", "trunk", "motorroad", "yes");
        }
    }

    @Test
    void bikesRespectAccessTags() {
        for (String id : BIKES) {
            Profile p = profile(id);
            forbidden(p, "highway", "residential", "bicycle", "no");
            forbidden(p, "highway", "residential", "access", "private");
            forbidden(p, "highway", "track", "vehicle", "agricultural");
            forbidden(p, "highway", "secondary", "bicycle", "use_sidepath");
            allowed(p, "highway", "residential", "access", "no", "bicycle", "yes");
            allowed(p, "highway", "cycleway");
        }
    }

    @Test
    void bikesUseFootwaysOnlyWhenSigned() {
        for (String id : BIKES) {
            Profile p = profile(id);
            forbidden(p, "highway", "footway");
            allowed(p, "highway", "footway", "bicycle", "designated");
            allowed(p, "highway", "footway", "bicycle", "yes");
        }
    }

    @Test
    void bikesFollowOnewayWithCyclingExceptions() {
        for (String id : BIKES) {
            Profile p = profile(id);
            Map<String, String> oneway = tags("highway", "residential", "oneway", "yes");
            assertTrue(p.allows(oneway, false));
            assertFalse(p.allows(oneway, true), id);
            assertTrue(p.allows(tags("highway", "residential", "oneway", "yes", "oneway:bicycle", "no"), true), id);
            assertTrue(p.allows(tags("highway", "residential", "oneway", "yes", "cycleway", "opposite_lane"), true), id);
        }
    }

    @Test
    void motorcyclesNeverUseCyclewaysOrFootways() {
        for (String id : MOTORCYCLES) {
            Profile p = profile(id);
            forbidden(p, "highway", "cycleway");
            forbidden(p, "highway", "footway");
            forbidden(p, "highway", "pedestrian");
            forbidden(p, "highway", "steps");
            forbidden(p, "highway", "path");
            forbidden(p, "highway", "residential", "motor_vehicle", "no");
            forbidden(p, "highway", "residential", "access", "private");
        }
    }

    @Test
    void motorcyclesIgnoreBicycleOnewayExceptions() {
        for (String id : MOTORCYCLES) {
            Profile p = profile(id);
            Map<String, String> contraflow = tags("highway", "residential", "oneway", "yes", "oneway:bicycle", "no");
            assertFalse(p.allows(contraflow, true), id);
            assertTrue(p.allows(contraflow, false), id);
        }
    }

    @Test
    void roadMotorcycleAvoidsMotorwaysAndTracks() {
        Profile p = profile("moto_road");
        forbidden(p, "highway", "motorway");
        forbidden(p, "highway", "track");
        forbidden(p, "highway", "secondary", "ford", "yes");
        allowed(p, "highway", "trunk");
    }

    @Test
    void offroadMotorcycleUsesOnlyTracksOpenToMotorVehicles() {
        Profile p = profile("moto_offroad");
        allowed(p, "highway", "track");
        forbidden(p, "highway", "track", "motor_vehicle", "no");
        forbidden(p, "highway", "track", "motor_vehicle", "forestry");
        forbidden(p, "highway", "track", "motor_vehicle", "agricultural");
        forbidden(p, "highway", "track", "access", "no");
        allowed(p, "highway", "track", "access", "no", "motorcycle", "yes");
        forbidden(p, "highway", "motorway");
    }

    @Test
    void preferencesFollowTheSubprofile() {
        Map<String, String> asphalt = tags("highway", "unclassified", "surface", "asphalt");
        Map<String, String> gravelRoad = tags("highway", "unclassified", "surface", "gravel");
        Map<String, String> track = tags("highway", "track", "surface", "dirt");
        Map<String, String> primary = tags("highway", "primary", "surface", "asphalt");

        assertTrue(factor("bike_road", asphalt) < factor("bike_road", gravelRoad));
        assertTrue(factor("gravel", gravelRoad) < factor("gravel", asphalt));
        assertTrue(factor("mtb", track) < factor("mtb", asphalt));
        assertTrue(factor("moto_offroad", track) < factor("moto_offroad", primary));
        assertTrue(factor("moto_road", primary) < factor("moto_road", gravelRoad));
    }

    @Test
    void mtbSkipsExtremeTrails() {
        forbidden(profile("mtb"), "highway", "path", "mtb:scale", "5");
        allowed(profile("mtb"), "highway", "path", "mtb:scale", "2");
    }

    private static Profile profile(String id) {
        return ProfileReader.readResource("profiles/" + id + ".yaml");
    }

    private static double factor(String id, Map<String, String> tags) {
        return profile(id).factor(tags, false);
    }

    private static void forbidden(Profile profile, String... keyValues) {
        Map<String, String> tags = tags(keyValues);
        assertFalse(profile.allows(tags, false) || profile.allows(tags, true), profile.id() + " " + tags);
    }

    private static void allowed(Profile profile, String... keyValues) {
        Map<String, String> tags = tags(keyValues);
        assertTrue(profile.allows(tags, false) && profile.allows(tags, true), profile.id() + " " + tags);
    }

    private static Map<String, String> tags(String... keyValues) {
        Map<String, String> tags = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            tags.put(keyValues[i], keyValues[i + 1]);
        }
        return tags;
    }
}
