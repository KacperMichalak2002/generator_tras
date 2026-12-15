package com.wsyska.kmichalak.routegenerator.services.impl;

import com.wsyska.kmichalak.routegenerator.dto.GpxFile;
import com.wsyska.kmichalak.routegenerator.dto.RenameRouteRequest;
import com.wsyska.kmichalak.routegenerator.dto.SaveRouteRequest;
import com.wsyska.kmichalak.routegenerator.dto.SavedRouteDetails;
import com.wsyska.kmichalak.routegenerator.dto.SavedRouteSummary;
import com.wsyska.kmichalak.routegenerator.entities.SavedRoute;
import com.wsyska.kmichalak.routegenerator.exceptions.ApiException;
import com.wsyska.kmichalak.routegenerator.repositories.SavedRouteRepository;
import com.wsyska.kmichalak.routegenerator.repositories.UserRepository;
import com.wsyska.kmichalak.routegenerator.services.RouteService;
import com.wsyska.kmichalak.routegenerator.services.SavedRouteService;
import com.wsyska.kmichalak.routegenerator.utils.GpxWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class SavedRouteServiceImpl implements SavedRouteService {

    private static final int MAX_POINTS = 50_000;

    private final SavedRouteRepository routes;
    private final UserRepository users;
    private final RouteService routeService;
    private final ObjectMapper objectMapper;

    public SavedRouteServiceImpl(SavedRouteRepository routes, UserRepository users, RouteService routeService,
                                 ObjectMapper objectMapper) {
        this.routes = routes;
        this.users = users;
        this.routeService = routeService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavedRouteSummary> list(long userId) {
        return routes.findAllByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public SavedRouteDetails get(long userId, long routeId) {
        return SavedRouteDetails.from(find(userId, routeId));
    }

    @Override
    @Transactional
    public SavedRouteDetails save(long userId, SaveRouteRequest request) {
        if (!routeService.isKnownSubprofile(request.subprofile())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_PROFILE",
                    "Nieznany podprofil: " + request.subprofile());
        }
        validateLineString(request.geometry());
        if (!users.existsById(userId)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND",
                    "Konto nie istnieje, zaloguj się ponownie");
        }

        SavedRoute route = new SavedRoute();
        route.setUser(users.getReferenceById(userId));
        route.setName(request.name().trim());
        route.setSubprofile(request.subprofile());
        route.setDistanceKm(request.distanceKm());
        route.setStartLat(request.startLat());
        route.setStartLon(request.startLon());
        route.setSeed(request.seed());
        route.setGeometry(request.geometry().toString());
        return SavedRouteDetails.from(routes.saveAndFlush(route));
    }

    @Override
    @Transactional
    public SavedRouteDetails rename(long userId, long routeId, RenameRouteRequest request) {
        SavedRoute route = find(userId, routeId);
        route.setName(request.name().trim());
        return SavedRouteDetails.from(route);
    }

    @Override
    @Transactional
    public void delete(long userId, long routeId) {
        routes.delete(find(userId, routeId));
    }

    @Override
    @Transactional(readOnly = true)
    public GpxFile exportGpx(long userId, long routeId) {
        SavedRoute route = find(userId, routeId);
        String gpx = GpxWriter.write(route.getName(), objectMapper.readTree(route.getGeometry()));
        return new GpxFile(fileName(route.getName()), gpx);
    }

    private static String fileName(String routeName) {
        String safe = routeName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "").strip();
        return (safe.isEmpty() ? "trasa" : safe) + ".gpx";
    }

    private SavedRoute find(long userId, long routeId) {
        return routes.findByIdAndUserId(routeId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ROUTE_NOT_FOUND",
                        "Nie znaleziono zapisanej trasy"));
    }

    private static void validateLineString(JsonNode geometry) {
        JsonNode coordinates = geometry.path("coordinates");
        boolean valid = geometry.isObject()
                && "LineString".equals(geometry.path("type").asString(""))
                && coordinates.isArray()
                && coordinates.size() >= 2
                && coordinates.size() <= MAX_POINTS;
        for (int i = 0; valid && i < coordinates.size(); i++) {
            valid = isLonLat(coordinates.get(i));
        }
        if (!valid) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_GEOMETRY",
                    "Geometria trasy musi być linią GeoJSON (LineString) z 2-" + MAX_POINTS + " punktami");
        }
    }

    private static boolean isLonLat(JsonNode point) {
        if (!point.isArray() || point.size() < 2 || !point.get(0).isNumber() || !point.get(1).isNumber()) {
            return false;
        }
        double lon = point.get(0).asDouble();
        double lat = point.get(1).asDouble();
        return lon >= -180 && lon <= 180 && lat >= -90 && lat <= 90;
    }
}
