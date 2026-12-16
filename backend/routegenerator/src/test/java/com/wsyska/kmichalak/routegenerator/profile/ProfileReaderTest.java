package com.wsyska.kmichalak.routegenerator.profile;

import com.wsyska.kmichalak.routegenerator.graph.CsrGraph;
import com.wsyska.kmichalak.routegenerator.graph.GraphBuilder;
import com.wsyska.kmichalak.routegenerator.routing.EdgeCost;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileReaderTest {

    private static final String TREKKING = """
            id: trekking
            name: Trekking
            vehicle: bike
            order: 4
            distanceKm:
              min: 10
              max: 150
            speedKmh: 18
            oneway: bicycle
            access:
              keys: [bicycle, access]
              allow: [yes, designated]
              deny: [no, private]
            highways:
              residential: 1.0
              track: 1.2
              footway:
                factor: 2.0
                onlyIfAllowed: true
            surfaces:
              default: 1.1
              asphalt: 0.9
            rules:
              - when:
                  ford: yes
                forbid: true
              - when:
                  tracktype: [grade4, grade5]
                factor: 1.5
            """;

    @Test
    void bundledProfilesAreValid() {
        for (String id : List.of("bike_road", "gravel", "mtb", "moto_road", "moto_offroad")) {
            Profile profile = ProfileReader.readResource("profiles/" + id + ".yaml");
            assertEquals(id, profile.id());
            assertEquals(List.of(), ProfileValidator.problems(profile), id);
        }
    }

    @Test
    void readsEverySectionOfTheFile() {
        Profile p = read(TREKKING);

        assertEquals("trekking", p.id());
        assertEquals("bike", p.vehicle());
        assertEquals(10, p.minKm());
        assertEquals(150, p.maxKm());
        assertEquals(18, p.speedKmh());
        assertEquals("bicycle", p.onewayVehicle());
        assertTrue(p.access().allow().contains("yes"), "YAML yes czytane jako tekst, nie true");
        assertTrue(p.highways().get("footway").onlyIfAllowed());
        assertEquals(1.1, p.defaultSurfaceFactor());
        assertEquals(0.9, p.surfaces().get("asphalt").doubleValue());
        assertEquals(2, p.rules().size());
        assertTrue(p.rules().get(0).forbid());
        assertEquals(1.2 * 1.1 * 1.5, p.factor(Map.of("highway", "track", "tracktype", "grade5"), false), 1e-9);
    }

    @Test
    void reportsMistakesWithFileName() {
        assertError("nieznane pole 'speed'", TREKKING.replace("speedKmh: 18", "speedKmh: 18\nspeed: 3"));
        assertError("brak pola highways", TREKKING.substring(0, TREKKING.indexOf("highways:")));
        assertError("musi być liczbą dodatnią", TREKKING.replace("residential: 1.0", "residential: -1"));
        assertError("albo factor, albo forbid", TREKKING.replace("    forbid: true", "    forbid: true\n    factor: 2"));
        assertError("distanceKm.max mniejsze", TREKKING.replace("max: 150", "max: 5"));
        assertError("niepoprawny YAML", "id: [a");
    }

    @Test
    void validatorFindsTagsThatAreNotImported() {
        Profile p = read(TREKKING.replace("tracktype: [grade4, grade5]", "lit: yes")
                .replace("track: 1.2", "track: 1.2\n  raceway: 1.0"));

        List<String> problems = ProfileValidator.problems(p);

        assertTrue(problems.stream().anyMatch(s -> s.contains("highway=raceway")), problems.toString());
        assertTrue(problems.stream().anyMatch(s -> s.contains("tag lit")), problems.toString());
    }

    @Test
    void newSubprofileIsJustAFileInTheProfilesDirectory() throws IOException {
        Path dir = Files.createTempDirectory("profiles");
        Path profile = Files.writeString(dir.resolve("trekking.yaml"), TREKKING);
        Path notes = Files.writeString(dir.resolve("notes.txt"), "to nie jest profil");
        try {
            List<Profile> bundled = List.of(ProfileReader.readResource("profiles/gravel.yaml"),
                    ProfileReader.readResource("profiles/moto_road.yaml"));

            Map<String, Profile> merged = ProfileRegistry.merge(bundled, ProfileRegistry.readDirectory(dir));

            assertEquals(List.of("gravel", "trekking", "moto_road"), List.copyOf(merged.keySet()));
        } finally {
            Files.delete(profile);
            Files.delete(notes);
            Files.delete(dir);
        }
    }

    @Test
    void externalFileReplacesBundledProfileWithTheSameId() {
        Profile bundled = ProfileReader.readResource("profiles/gravel.yaml");
        Profile external = read(TREKKING.replace("id: trekking", "id: gravel").replace("min: 10", "min: 7"));

        Map<String, Profile> merged = ProfileRegistry.merge(List.of(bundled), List.of(external));

        assertEquals(7, merged.get("gravel").minKm());
        assertThrows(ProfileFormatException.class, () -> ProfileRegistry.merge(List.of(bundled, bundled), List.of()));
        assertThrows(ProfileFormatException.class, () -> ProfileRegistry.merge(List.of(), List.of()));
    }

    @Test
    void costMultipliesLengthAndForbidsWhatTheProfileForbids() {
        GraphBuilder b = new GraphBuilder();
        int a = b.addNode(50.0, 20.0);
        int c = b.addNode(50.0, 20.01);
        int road = b.attributes(Map.of("highway", "track", "tracktype", "grade4", "oneway", "yes"));
        b.addWaySegment(a, c, 700, road, 1, new float[0], new float[0], 0);
        CsrGraph g = b.build();

        EdgeCost cost = ProfileCost.of(read(TREKKING), g);

        int forward = g.firstEdge(a);
        int backward = g.firstEdge(c);
        assertEquals(700 * 1.2 * 1.1 * 1.5, cost.cost(g, forward), 1e-6);
        assertTrue(EdgeCost.isForbidden(cost.cost(g, backward)));
    }

    private static Profile read(String yaml) {
        return ProfileReader.read("test.yaml", new StringReader(yaml));
    }

    private static void assertError(String fragment, String yaml) {
        ProfileFormatException e = assertThrows(ProfileFormatException.class, () -> read(yaml));
        assertTrue(e.getMessage().startsWith("test.yaml: "), e.getMessage());
        assertTrue(e.getMessage().contains(fragment), e.getMessage());
    }
}
