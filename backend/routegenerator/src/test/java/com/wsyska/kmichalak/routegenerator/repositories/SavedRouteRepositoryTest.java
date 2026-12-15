package com.wsyska.kmichalak.routegenerator.repositories;

import com.wsyska.kmichalak.routegenerator.TestcontainersConfiguration;
import com.wsyska.kmichalak.routegenerator.entities.SavedRoute;
import com.wsyska.kmichalak.routegenerator.entities.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class SavedRouteRepositoryTest {

    private static final String LINE = "{\"type\":\"LineString\",\"coordinates\":[[20.6,50.8],[20.7,50.9]]}";

    @Autowired
    private UserRepository users;

    @Autowired
    private SavedRouteRepository routes;

    @Autowired
    private EntityManager em;

    @Test
    void findsUserByEmail() {
        users.save(new User("ala@example.com", "Ala", "hash"));

        assertThat(users.findByEmail("ala@example.com")).isPresent();
        assertThat(users.existsByEmail("ala@example.com")).isTrue();
        assertThat(users.existsByEmail("ola@example.com")).isFalse();
    }

    @Test
    void storesGeometryAsJsonAndScopesRoutesToOwner() {
        User ala = users.save(new User("ala@example.com", "Ala", "hash"));
        User ola = users.save(new User("ola@example.com", "Ola", "hash"));
        SavedRoute route = routes.save(route(ala, "Pętla"));
        flushAndClear();

        SavedRoute loaded = routes.findByIdAndUserId(route.getId(), ala.getId()).orElseThrow();
        assertThat(loaded.getGeometry()).contains("LineString");
        assertThat(loaded.getCreatedAt()).isNotNull();
        assertThat(routes.findByIdAndUserId(route.getId(), ola.getId())).isEmpty();
        assertThat(routes.findAllByUserIdOrderByCreatedAtDesc(ala.getId())).hasSize(1);
        assertThat(routes.findAllByUserIdOrderByCreatedAtDesc(ola.getId())).isEmpty();
    }

    @Test
    void deletingUserRemovesTheirRoutes() {
        User ala = users.save(new User("ala@example.com", "Ala", "hash"));
        routes.save(route(ala, "Pierwsza"));
        routes.save(route(ala, "Druga"));
        flushAndClear();

        users.deleteById(ala.getId());
        flushAndClear();

        assertThat(routes.count()).isZero();
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private static SavedRoute route(User owner, String name) {
        SavedRoute route = new SavedRoute();
        route.setUser(owner);
        route.setName(name);
        route.setSubprofile("bike_road");
        route.setDistanceKm(42.5);
        route.setStartLat(50.87);
        route.setStartLon(20.63);
        route.setSeed(7L);
        route.setGeometry(LINE);
        return route;
    }
}
