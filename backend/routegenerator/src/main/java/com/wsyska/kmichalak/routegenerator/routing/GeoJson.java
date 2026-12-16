package com.wsyska.kmichalak.routegenerator.routing;

import com.wsyska.kmichalak.routegenerator.graph.Graph;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public final class GeoJson {

    private GeoJson() {
    }

    public static String feature(Graph graph, PathResult path, Map<String, ?> properties) {
        StringBuilder sb = new StringBuilder("{\"type\":\"Feature\",\"properties\":{");
        boolean first = true;
        for (Map.Entry<String, ?> p : properties.entrySet()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('"').append(escape(p.getKey())).append("\":");
            appendValue(sb, p.getValue());
        }
        sb.append("},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[");
        int[] edges = path.edges();
        for (int k = 0; k < edges.length; k++) {
            int e = edges[k];
            for (int i = k == 0 ? 0 : 1; i < graph.edgePointCount(e); i++) {
                if (k > 0 || i > 0) {
                    sb.append(',');
                }
                sb.append(String.format(Locale.ROOT, "[%.7f,%.7f]", graph.edgePointLon(e, i), graph.edgePointLat(e, i)));
            }
        }
        return sb.append("]}}").toString();
    }

    public static String featureCollection(List<String> features) {
        return featureCollection(features, List.of());
    }

    public static String featureCollection(List<String> features, List<String> warnings) {
        String warningList = warnings.isEmpty()
                ? ""
                : "\"warnings\":[" + warnings.stream()
                        .map(w -> "\"" + escape(w) + "\"")
                        .collect(Collectors.joining(",")) + "],";
        return "{\"type\":\"FeatureCollection\"," + warningList
                + "\"features\":[" + String.join(",", features) + "]}";
    }

    private static void appendValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(String.format(Locale.ROOT, "%s", value));
        } else if (value instanceof Map<?, ?> map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append('"').append(escape(String.valueOf(entry.getKey()))).append("\":");
                appendValue(sb, entry.getValue());
            }
            sb.append('}');
        } else if (value instanceof List<?> list) {
            sb.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                appendValue(sb, list.get(i));
            }
            sb.append(']');
        } else {
            sb.append('"').append(escape(String.valueOf(value))).append('"');
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
