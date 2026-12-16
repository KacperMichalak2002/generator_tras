package com.wsyska.kmichalak.routegenerator.osm;

import com.wsyska.kmichalak.routegenerator.graph.GraphFile;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.HashSet;
import java.util.Set;

import static com.wsyska.kmichalak.routegenerator.graph.GraphAssertions.assertSameGraph;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphLoaderTest {

    private static final OsmGraphImporter.Options OPTIONS = OsmGraphImporter.Options.defaults().withMinComponentNodes(1);

    @Test
    void firstLoadImportsThenGraphFileIsUsed() throws IOException {
        Path pbf = copyFixture();
        Path graphFile = GraphLoader.defaultGraphFile(pbf);

        GraphLoader.Loaded first = GraphLoader.load(pbf, graphFile, OPTIONS);
        GraphLoader.Loaded second = GraphLoader.load(pbf, graphFile, OPTIONS);

        assertFalse(first.fromGraphFile());
        assertNotNull(first.importStats());
        assertTrue(Files.exists(graphFile));
        assertTrue(second.fromGraphFile());
        assertNull(second.importStats());
        assertSameGraph(first.graph(), second.graph());
        assertEquals("import.osm.pbf.graph", graphFile.getFileName().toString());
    }

    @Test
    void changedPbfTriggersImport() throws IOException {
        Path pbf = copyFixture();
        Path graphFile = GraphLoader.defaultGraphFile(pbf);
        GraphLoader.load(pbf, graphFile, OPTIONS);

        Files.setLastModifiedTime(pbf, FileTime.fromMillis(Files.getLastModifiedTime(pbf).toMillis() + 60_000));
        GraphLoader.Loaded reloaded = GraphLoader.load(pbf, graphFile, OPTIONS);

        assertFalse(reloaded.fromGraphFile());
        assertTrue(reloaded.note().startsWith("plik PBF albo ustawienia"));
        assertTrue(GraphLoader.load(pbf, graphFile, OPTIONS).fromGraphFile());
    }

    @Test
    void changedImportSettingsTriggerImport() throws IOException {
        Path pbf = copyFixture();
        Path graphFile = GraphLoader.defaultGraphFile(pbf);
        GraphLoader.load(pbf, graphFile, OPTIONS);

        Set<String> noTracks = new HashSet<>(RoadFilter.ROUTABLE_HIGHWAYS);
        noTracks.remove("track");
        OsmGraphImporter.Options other = new OsmGraphImporter.Options(
                new RoadFilter(noTracks, RoadFilter.KEPT_TAG_KEYS), 1);

        assertNotEquals(GraphLoader.settingsHash(OPTIONS), GraphLoader.settingsHash(other));
        assertFalse(GraphLoader.load(pbf, graphFile, other).fromGraphFile());
        assertFalse(GraphLoader.load(pbf, graphFile, OsmGraphImporter.Options.defaults()).fromGraphFile());
    }

    @Test
    void corruptedGraphFileIsRebuilt() throws IOException {
        Path pbf = copyFixture();
        Path graphFile = GraphLoader.defaultGraphFile(pbf);
        GraphLoader.Loaded original = GraphLoader.load(pbf, graphFile, OPTIONS);
        Files.write(graphFile, "zepsuty plik".getBytes());

        GraphLoader.Loaded rebuilt = GraphLoader.load(pbf, graphFile, OPTIONS);

        assertFalse(rebuilt.fromGraphFile());
        assertTrue(rebuilt.note().startsWith("nie udało się odczytać pliku grafu"));
        assertSameGraph(original.graph(), GraphFile.read(graphFile));
    }

    @Test
    void graphFileAloneIsEnough() throws IOException {
        Path pbf = copyFixture();
        Path graphFile = GraphLoader.defaultGraphFile(pbf);
        GraphLoader.Loaded imported = GraphLoader.load(pbf, graphFile, OPTIONS);
        Files.delete(pbf);

        GraphLoader.Loaded loaded = GraphLoader.load(pbf, graphFile, OPTIONS);

        assertTrue(loaded.fromGraphFile());
        assertSameGraph(imported.graph(), loaded.graph());
    }

    @Test
    void missingBothFilesIsAnError() throws IOException {
        Path dir = Files.createTempDirectory("loader-test");
        Path pbf = dir.resolve("brak.osm.pbf");

        assertThrows(IOException.class, () -> GraphLoader.load(pbf, GraphLoader.defaultGraphFile(pbf), OPTIONS));
    }

    private static Path copyFixture() throws IOException {
        Path dir = Files.createTempDirectory("loader-test");
        dir.toFile().deleteOnExit();
        Path pbf = dir.resolve("import.osm.pbf");
        try (InputStream in = GraphLoaderTest.class.getResourceAsStream("/osm/import.osm.pbf")) {
            Files.copy(in, pbf);
        }
        return pbf;
    }
}
