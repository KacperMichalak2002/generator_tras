package com.wsyska.kmichalak.routegenerator.utils;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

public final class GpxWriter {

    private GpxWriter() {
    }

    public static String write(String name, JsonNode lineString) {
        JsonNode coordinates = lineString.path("coordinates");
        StringBuilder gpx = new StringBuilder(64 + coordinates.size() * 48);
        gpx.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<gpx version=\"1.1\" creator=\"Generator Tras\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
                .append("  <trk>\n")
                .append("    <name>").append(escape(name)).append("</name>\n")
                .append("    <trkseg>\n");
        for (JsonNode point : coordinates) {
            gpx.append("      <trkpt lat=\"").append(decimal(point.get(1)))
                    .append("\" lon=\"").append(decimal(point.get(0))).append("\"/>\n");
        }
        gpx.append("    </trkseg>\n")
                .append("  </trk>\n")
                .append("</gpx>\n");
        return gpx.toString();
    }

    private static String decimal(JsonNode value) {
        return BigDecimal.valueOf(value.asDouble()).stripTrailingZeros().toPlainString();
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> {
                    if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }
}
