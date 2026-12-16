package com.wsyska.kmichalak.routegenerator.controllers;

import com.wsyska.kmichalak.routegenerator.dto.LoopRequest;
import com.wsyska.kmichalak.routegenerator.dto.ProfileDto;
import com.wsyska.kmichalak.routegenerator.services.RouteService;
import com.wsyska.kmichalak.routegenerator.services.RoutingEngine;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/routes")
public class RouteController {

    private final RouteService routeService;
    private final RoutingEngine engine;

    public RouteController(RouteService routeService, RoutingEngine engine) {
        this.routeService = routeService;
        this.engine = engine;
    }

    @PostMapping("/loop")
    public ResponseEntity<String> loop(@Valid @RequestBody LoopRequest request) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(routeService.generateLoop(request));
    }

    @GetMapping("/profiles")
    public List<ProfileDto> profiles() {
        return routeService.profiles();
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return engine.status();
    }
}
