package com.wsyska.kmichalak.routegenerator.controllers;

import com.wsyska.kmichalak.routegenerator.dto.RenameRouteRequest;
import com.wsyska.kmichalak.routegenerator.dto.SaveRouteRequest;
import com.wsyska.kmichalak.routegenerator.dto.SavedRouteDetails;
import com.wsyska.kmichalak.routegenerator.dto.SavedRouteSummary;
import com.wsyska.kmichalak.routegenerator.services.SavedRouteService;
import com.wsyska.kmichalak.routegenerator.services.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/me/routes")
public class SavedRouteController {

    private final SavedRouteService savedRouteService;
    private final TokenService tokenService;

    public SavedRouteController(SavedRouteService savedRouteService, TokenService tokenService) {
        this.savedRouteService = savedRouteService;
        this.tokenService = tokenService;
    }

    @GetMapping
    public List<SavedRouteSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return savedRouteService.list(tokenService.userId(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedRouteDetails save(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SaveRouteRequest request) {
        return savedRouteService.save(tokenService.userId(jwt), request);
    }

    @GetMapping("/{id}")
    public SavedRouteDetails get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return savedRouteService.get(tokenService.userId(jwt), id);
    }

    @PatchMapping("/{id}")
    public SavedRouteDetails rename(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                    @Valid @RequestBody RenameRouteRequest request) {
        return savedRouteService.rename(tokenService.userId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        savedRouteService.delete(tokenService.userId(jwt), id);
    }
}
