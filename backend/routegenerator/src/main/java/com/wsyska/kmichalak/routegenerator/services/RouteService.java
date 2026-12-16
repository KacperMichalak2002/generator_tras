package com.wsyska.kmichalak.routegenerator.services;

import com.wsyska.kmichalak.routegenerator.dto.LoopRequest;
import com.wsyska.kmichalak.routegenerator.dto.ProfileDto;

import java.util.List;

public interface RouteService {

    String generateLoop(LoopRequest request);

    boolean isKnownSubprofile(String subprofile);

    List<ProfileDto> profiles();
}
