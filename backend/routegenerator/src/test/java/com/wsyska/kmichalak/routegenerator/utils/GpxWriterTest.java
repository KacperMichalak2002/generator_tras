package com.wsyska.kmichalak.routegenerator.utils;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class GpxWriterTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void writesTrackPointsInLatLonOrder() {
        JsonNode line = JSON.readTree("{\"type\":\"LineString\",\"coordinates\":[[20.63,50.87],[20.7,50.9]]}");

        String gpx = GpxWriter.write("Pętla", line);

        assertThat(gpx).startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        assertThat(gpx).contains("<name>Pętla</name>");
        assertThat(gpx).contains("<trkpt lat=\"50.87\" lon=\"20.63\"/>");
        assertThat(gpx).contains("<trkpt lat=\"50.9\" lon=\"20.7\"/>");
        assertThat(gpx.split("<trkpt", -1)).hasSize(3);
    }

    @Test
    void escapesNameAndAvoidsScientificNotation() {
        JsonNode line = JSON.readTree("{\"type\":\"LineString\",\"coordinates\":[[0.00001,51.5],[-0.1,51.5]]}");

        String gpx = GpxWriter.write("A & <B> \"C\"", line);

        assertThat(gpx).contains("<name>A &amp; &lt;B&gt; &quot;C&quot;</name>");
        assertThat(gpx).contains("lon=\"0.00001\"");
        assertThat(gpx).doesNotContain("E-");
    }
}
