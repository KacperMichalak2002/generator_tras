package com.wsyska.kmichalak.routegenerator.controllers;

import com.jayway.jsonpath.JsonPath;
import com.wsyska.kmichalak.routegenerator.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SavedRouteIntegrationTest {

    private static final String LINE = "{\"type\":\"LineString\",\"coordinates\":[[20.63,50.87],[20.70,50.90],[20.63,50.87]]}";

    @Autowired
    private MockMvc mvc;

    private String ala;
    private String ola;

    @BeforeEach
    void registerUsers() throws Exception {
        ala = register("Ala");
        ola = register("Ola");
    }

    @Test
    void savesListsReadsRenamesAndDeletesRoute() throws Exception {
        long id = save(ala, "Pętla wokół Kielc");

        mvc.perform(as(ala, get("/api/me/routes")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Pętla wokół Kielc"))
                .andExpect(jsonPath("$[0].distanceKm").value(42.5))
                .andExpect(jsonPath("$[0].geometry").doesNotExist());

        mvc.perform(as(ala, get("/api/me/routes/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.geometry.type").value("LineString"))
                .andExpect(jsonPath("$.geometry.coordinates", hasSize(3)))
                .andExpect(jsonPath("$.seed").value(7))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mvc.perform(as(ala, patch("/api/me/routes/" + id)).content("{\"name\":\"Nowa nazwa\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nowa nazwa"));

        mvc.perform(as(ala, delete("/api/me/routes/" + id))).andExpect(status().isNoContent());
        mvc.perform(as(ala, get("/api/me/routes/" + id))).andExpect(status().isNotFound());
        mvc.perform(as(ala, get("/api/me/routes"))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void otherUserCannotSeeOrChangeRoute() throws Exception {
        long id = save(ala, "Moja trasa");

        mvc.perform(as(ola, get("/api/me/routes"))).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(as(ola, get("/api/me/routes/" + id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"));
        mvc.perform(as(ola, patch("/api/me/routes/" + id)).content("{\"name\":\"Cudza\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(as(ola, delete("/api/me/routes/" + id))).andExpect(status().isNotFound());
        mvc.perform(as(ala, get("/api/me/routes/" + id))).andExpect(jsonPath("$.name").value("Moja trasa"));
    }

    @Test
    void rejectsInvalidGeometryAndUnknownProfile() throws Exception {
        mvc.perform(as(ala, post("/api/me/routes"))
                        .content(body("Punkt", "bike_road", "{\"type\":\"Point\",\"coordinates\":[20.6,50.8]}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_GEOMETRY"));
        mvc.perform(as(ala, post("/api/me/routes"))
                        .content(body("Jeden punkt", "bike_road", "{\"type\":\"LineString\",\"coordinates\":[[20.6,50.8]]}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_GEOMETRY"));
        mvc.perform(as(ala, post("/api/me/routes"))
                        .content(body("Poza mapą", "bike_road", "{\"type\":\"LineString\",\"coordinates\":[[200,50],[20,50]]}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_GEOMETRY"));
        mvc.perform(as(ala, post("/api/me/routes")).content(body("Rakieta", "rocket", LINE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNKNOWN_PROFILE"));
        mvc.perform(as(ala, post("/api/me/routes")).content(body("", "bike_road", LINE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }

    @Test
    void rejectsPositionsWithExtraOrNonNumericValues() throws Exception {
        mvc.perform(as(ala, post("/api/me/routes"))
                        .content(body("Za dużo", "bike_road",
                                "{\"type\":\"LineString\",\"coordinates\":[[20.6,50.8,100,\"x\"],[20.7,50.9]]}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_GEOMETRY"));
        mvc.perform(as(ala, post("/api/me/routes"))
                        .content(body("Tekst", "bike_road",
                                "{\"type\":\"LineString\",\"coordinates\":[[20.6,\"50.8\"],[20.7,50.9]]}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_GEOMETRY"));
    }

    @Test
    void storesOnlyTheNormalizedLineString() throws Exception {
        String geometry = "{\"type\":\"LineString\",\"extra\":{\"a\":1},\"coordinates\":[[20,50,210.5],[21,51]]}";
        String response = mvc.perform(as(ala, post("/api/me/routes")).content(body("Czysta", "bike_road", geometry)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(response, "$.id")).longValue();

        mvc.perform(as(ala, get("/api/me/routes/" + id)))
                .andExpect(jsonPath("$.geometry.extra").doesNotExist())
                .andExpect(jsonPath("$.geometry.coordinates[0][0]").value(20.0))
                .andExpect(jsonPath("$.geometry.coordinates[0][2]").value(210.5))
                .andExpect(jsonPath("$.geometry.coordinates[1]", hasSize(2)));
    }

    @Test
    void rejectsTooLargeRequestBody() throws Exception {
        String padding = "x".repeat(5 * 1024 * 1024);
        String oversized = "{\"type\":\"LineString\",\"pad\":\"" + padding + "\",\"coordinates\":[[20,50],[21,51]]}";

        mvc.perform(as(ala, post("/api/me/routes")).content(body("Duża", "bike_road", oversized)))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value("PAYLOAD_TOO_LARGE"));
    }

    @Test
    void frameworkErrorsAreProblemDetailsWithCode() throws Exception {
        mvc.perform(as(ala, put("/api/me/routes")).content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
        mvc.perform(as(ala, post("/api/me/routes")).contentType(MediaType.TEXT_PLAIN).content("tekst"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mvc.perform(as(ala, get("/api/me/routes/abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
        mvc.perform(as(ala, get("/api/me/nie-ma-takiego-adresu")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void exportsRouteAsGpxAttachment() throws Exception {
        long id = save(ala, "Pętla wokół Kielc");

        mvc.perform(as(ala, get("/api/me/routes/" + id + "/gpx")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", startsWith("application/gpx+xml")))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString(".gpx")))
                .andExpect(content().string(containsString("<trkpt lat=\"50.87\" lon=\"20.63\"/>")));
        mvc.perform(as(ola, get("/api/me/routes/" + id + "/gpx"))).andExpect(status().isNotFound());
    }

    @Test
    void deletingAccountRemovesUserAndRoutes() throws Exception {
        save(ala, "Pierwsza");
        save(ala, "Druga");

        mvc.perform(as(ala, delete("/api/me"))).andExpect(status().isNoContent());

        mvc.perform(as(ala, get("/api/me")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
        mvc.perform(as(ala, get("/api/me/routes"))).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(as(ola, get("/api/me"))).andExpect(status().isOk());
    }

    @Test
    void requiresAuthentication() throws Exception {
        mvc.perform(get("/api/me/routes")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/me/routes").contentType(MediaType.APPLICATION_JSON).content(body("x", "bike_road", LINE)))
                .andExpect(status().isUnauthorized());
    }

    private long save(String token, String name) throws Exception {
        String response = mvc.perform(as(token, post("/api/me/routes")).content(body(name, "bike_road", LINE)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private String register(String name) throws Exception {
        String email = name.toLowerCase() + "-" + UUID.randomUUID() + "@example.com";
        String response = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"tajnehaslo\"}".formatted(name, email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static String body(String name, String subprofile, String geometry) {
        return """
                {"name":"%s","subprofile":"%s","distanceKm":42.5,"startLat":50.87,"startLon":20.63,"seed":7,"geometry":%s}"""
                .formatted(name, subprofile, geometry);
    }
}
