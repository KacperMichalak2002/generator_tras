package com.wsyska.kmichalak.routegenerator.services;

import com.wsyska.kmichalak.routegenerator.dto.GpxFile;
import com.wsyska.kmichalak.routegenerator.dto.RenameRouteRequest;
import com.wsyska.kmichalak.routegenerator.dto.SaveRouteRequest;
import com.wsyska.kmichalak.routegenerator.dto.SavedRouteDetails;
import com.wsyska.kmichalak.routegenerator.dto.SavedRouteSummary;

import java.util.List;

public interface SavedRouteService {

    List<SavedRouteSummary> list(long userId);

    SavedRouteDetails get(long userId, long routeId);

    SavedRouteDetails save(long userId, SaveRouteRequest request);

    SavedRouteDetails rename(long userId, long routeId, RenameRouteRequest request);

    void delete(long userId, long routeId);

    GpxFile exportGpx(long userId, long routeId);
}
