package com.wsyska.kmichalak.routegenerator.profile;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class ProfileReader {

    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
    private static final Set<String> TOP_LEVEL_KEYS = Set.of(
            "id", "name", "vehicle", "order", "distanceKm", "speedKmh", "oneway",
            "access", "highways", "surfaces", "rules");
    private static final String DEFAULT_SURFACE = "default";

    private final String source;

    private ProfileReader(String source) {
        this.source = source;
    }

    public static Profile read(String source, Reader reader) {
        Object document;
        try {
            document = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
        } catch (YAMLException e) {
            throw new ProfileFormatException(source + ": niepoprawny YAML: " + e.getMessage(), e);
        }
        return new ProfileReader(source).profile(document);
    }

    public static Profile read(String source, Object document) {
        return new ProfileReader(source).profile(document);
    }

    public static Profile readResource(String path) {
        InputStream in = ProfileReader.class.getClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new ProfileFormatException("Brak pliku profilu " + path);
        }
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return read(path, reader);
        } catch (IOException e) {
            throw new ProfileFormatException(path + ": " + e.getMessage(), e);
        }
    }

    private Profile profile(Object document) {
        Map<String, Object> root = map(document, "profil");
        for (String key : root.keySet()) {
            if (!TOP_LEVEL_KEYS.contains(key)) {
                throw error("nieznane pole '" + key + "'");
            }
        }
        String id = text(root, "id");
        if (!ID.matcher(id).matches()) {
            throw error("id może zawierać tylko małe litery, cyfry i _: " + id);
        }
        Map<String, Object> distance = map(required(root, "distanceKm"), "distanceKm");
        double minKm = positive(distance, "min");
        double maxKm = positive(distance, "max");
        if (maxKm < minKm) {
            throw error("distanceKm.max mniejsze niż distanceKm.min");
        }
        Object order = root.get("order");
        return new Profile(
                id,
                text(root, "name"),
                text(root, "vehicle"),
                order == null ? 100 : (int) number(order, "order"),
                minKm,
                maxKm,
                positive(root, "speedKmh"),
                root.get("oneway") == null ? null : tagValue(root.get("oneway"), "oneway"),
                access(map(required(root, "access"), "access")),
                highways(map(required(root, "highways"), "highways")),
                surfaces(root.get("surfaces")),
                defaultSurface(root.get("surfaces")),
                rules(root.get("rules")));
    }

    private Profile.AccessRule access(Map<String, Object> access) {
        List<String> keys = new ArrayList<>(values(required(access, "keys"), "access.keys"));
        if (keys.isEmpty()) {
            throw error("access.keys nie może być puste");
        }
        Object allow = access.get("allow");
        Object deny = access.get("deny");
        return new Profile.AccessRule(List.copyOf(keys),
                allow == null ? Set.of() : Set.copyOf(values(allow, "access.allow")),
                deny == null ? Set.of() : Set.copyOf(values(deny, "access.deny")));
    }

    private Map<String, Profile.HighwayRule> highways(Map<String, Object> highways) {
        if (highways.isEmpty()) {
            throw error("highways nie może być puste");
        }
        Map<String, Profile.HighwayRule> result = new LinkedHashMap<>();
        highways.forEach((highway, setting) -> {
            String field = "highways." + highway;
            if (setting instanceof Map<?, ?>) {
                Map<String, Object> rule = map(setting, field);
                Object onlyIfAllowed = rule.get("onlyIfAllowed");
                if (onlyIfAllowed != null && !(onlyIfAllowed instanceof Boolean)) {
                    throw error(field + ".onlyIfAllowed musi być true albo false");
                }
                result.put(highway, new Profile.HighwayRule(positive(rule, "factor", field),
                        Boolean.TRUE.equals(onlyIfAllowed)));
            } else {
                result.put(highway, new Profile.HighwayRule(positive(setting, field), false));
            }
        });
        return Map.copyOf(result);
    }

    private Map<String, Double> surfaces(Object node) {
        if (node == null) {
            return Map.of();
        }
        Map<String, Double> result = new LinkedHashMap<>();
        map(node, "surfaces").forEach((surface, weight) -> {
            if (!DEFAULT_SURFACE.equals(surface)) {
                result.put(surface, positive(weight, "surfaces." + surface));
            }
        });
        return Map.copyOf(result);
    }

    private double defaultSurface(Object node) {
        if (node == null) {
            return 1;
        }
        Object value = map(node, "surfaces").get(DEFAULT_SURFACE);
        return value == null ? 1 : positive(value, "surfaces.default");
    }

    private List<Profile.TagRule> rules(Object node) {
        if (node == null) {
            return List.of();
        }
        if (!(node instanceof List<?> list)) {
            throw error("rules musi być listą");
        }
        List<Profile.TagRule> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            String field = "rules[" + i + "]";
            Map<String, Object> rule = map(list.get(i), field);
            Map<String, Object> when = map(required(rule, "when", field), field + ".when");
            if (when.isEmpty()) {
                throw error(field + ".when nie może być puste");
            }
            Map<String, Set<String>> conditions = new LinkedHashMap<>();
            when.forEach((key, accepted) ->
                    conditions.put(key, Set.copyOf(values(accepted, field + ".when." + key))));

            Object forbid = rule.get("forbid");
            Object factor = rule.get("factor");
            if (forbid != null && !(forbid instanceof Boolean)) {
                throw error(field + ".forbid musi być true albo false");
            }
            boolean forbidden = Boolean.TRUE.equals(forbid);
            if (forbidden == (factor != null)) {
                throw error(field + " musi mieć albo factor, albo forbid: true");
            }
            result.add(new Profile.TagRule(Map.copyOf(conditions),
                    forbidden ? 1 : positive(factor, field + ".factor"), forbidden));
        }
        return List.copyOf(result);
    }

    private Collection<String> values(Object node, String field) {
        Set<String> result = new LinkedHashSet<>();
        if (node instanceof List<?> list) {
            for (Object item : list) {
                result.add(tagValue(item, field));
            }
        } else {
            result.add(tagValue(node, field));
        }
        return result;
    }

    private String tagValue(Object value, String field) {
        if (value instanceof Boolean b) {
            return b ? "yes" : "no";
        }
        if (value instanceof String || value instanceof Number) {
            return value.toString();
        }
        throw error(field + " musi być tekstem albo listą tekstów");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object node, String field) {
        if (!(node instanceof Map<?, ?> map)) {
            throw error(field + " musi być mapą klucz: wartość");
        }
        for (Object key : map.keySet()) {
            if (!(key instanceof String)) {
                throw error(field + ": klucz " + key + " musi być tekstem");
            }
        }
        return (Map<String, Object>) map;
    }

    private Object required(Map<String, Object> map, String key) {
        return required(map, key, null);
    }

    private Object required(Map<String, Object> map, String key, String parent) {
        Object value = map.get(key);
        if (value == null) {
            throw error("brak pola " + (parent == null ? key : parent + "." + key));
        }
        return value;
    }

    private String text(Map<String, Object> map, String key) {
        Object value = required(map, key);
        if (!(value instanceof String s) || s.isBlank()) {
            throw error(key + " musi być niepustym tekstem");
        }
        return s;
    }

    private double positive(Map<String, Object> map, String key) {
        return positive(required(map, key), key);
    }

    private double positive(Map<String, Object> map, String key, String parent) {
        return positive(required(map, key, parent), parent + "." + key);
    }

    private double positive(Object value, String field) {
        double number = number(value, field);
        if (!(number > 0) || !Double.isFinite(number)) {
            throw error(field + " musi być liczbą dodatnią");
        }
        return number;
    }

    private double number(Object value, String field) {
        if (!(value instanceof Number n)) {
            throw error(field + " musi być liczbą");
        }
        return n.doubleValue();
    }

    private ProfileFormatException error(String message) {
        return new ProfileFormatException(source + ": " + message);
    }
}
