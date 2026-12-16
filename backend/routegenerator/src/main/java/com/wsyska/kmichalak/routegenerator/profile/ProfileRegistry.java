package com.wsyska.kmichalak.routegenerator.profile;

import com.wsyska.kmichalak.routegenerator.config.RoutingProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class ProfileRegistry {

    private static final Logger log = LoggerFactory.getLogger(ProfileRegistry.class);
    private static final String CLASSPATH_PATTERN = "classpath*:profiles/*.yaml";

    private final Map<String, Profile> profiles;

    public ProfileRegistry(RoutingProperties properties) throws IOException {
        List<Profile> bundled = new ArrayList<>();
        for (Resource resource : new PathMatchingResourcePatternResolver().getResources(CLASSPATH_PATTERN)) {
            try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                bundled.add(ProfileReader.read(String.valueOf(resource.getFilename()), reader));
            }
        }
        String directory = properties.profilesDir();
        List<Profile> external = directory == null || directory.isBlank()
                ? List.of()
                : readDirectory(Path.of(directory));
        this.profiles = merge(bundled, external);
        log.info("Profile tras: {}", profiles.keySet());
    }

    public static List<Profile> readDirectory(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            throw new ProfileFormatException("Katalog profili nie istnieje: " + directory.toAbsolutePath());
        }
        try (Stream<Path> files = Files.list(directory)) {
            List<Path> yamlFiles = files
                    .filter(file -> file.getFileName().toString().matches(".*\\.ya?ml"))
                    .sorted()
                    .toList();
            List<Profile> result = new ArrayList<>();
            for (Path file : yamlFiles) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    result.add(ProfileReader.read(file.toString(), reader));
                }
            }
            return result;
        }
    }

    static Map<String, Profile> merge(Collection<Profile> bundled, Collection<Profile> external) {
        Map<String, Profile> byId = new LinkedHashMap<>();
        for (Profile profile : bundled) {
            if (byId.putIfAbsent(profile.id(), profile) != null) {
                throw new ProfileFormatException("Dwa profile o id " + profile.id());
            }
        }
        Map<String, Profile> externalById = new LinkedHashMap<>();
        for (Profile profile : external) {
            if (externalById.putIfAbsent(profile.id(), profile) != null) {
                throw new ProfileFormatException("Dwa zewnętrzne profile o id " + profile.id());
            }
        }
        byId.putAll(externalById);
        if (byId.isEmpty()) {
            throw new ProfileFormatException("Nie znaleziono żadnego profilu tras");
        }
        List<String> problems = byId.values().stream()
                .flatMap(profile -> ProfileValidator.problems(profile).stream()
                        .map(problem -> profile.id() + ": " + problem))
                .toList();
        if (!problems.isEmpty()) {
            throw new ProfileFormatException("Błędy w profilach tras: " + String.join("; ", problems));
        }
        return byId.values().stream()
                .sorted(Comparator.comparing(Profile::vehicle)
                        .thenComparingInt(Profile::order)
                        .thenComparing(Profile::id))
                .collect(Collectors.toMap(Profile::id, p -> p, (a, b) -> a, LinkedHashMap::new));
    }

    public List<Profile> all() {
        return List.copyOf(profiles.values());
    }

    public Optional<Profile> find(String id) {
        return Optional.ofNullable(profiles.get(id));
    }
}
