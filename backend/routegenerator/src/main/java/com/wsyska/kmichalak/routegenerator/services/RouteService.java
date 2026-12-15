package com.wsyska.kmichalak.routegenerator.services;

import com.wsyska.kmichalak.routegenerator.dto.LoopRequest;

public interface RouteService {

    String generateLoop(LoopRequest request);

    boolean isKnownSubprofile(String subprofile);
}
