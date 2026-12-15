package com.wsyska.kmichalak.routegenerator.controllers;

import com.wsyska.kmichalak.routegenerator.dto.UserDto;
import com.wsyska.kmichalak.routegenerator.services.TokenService;
import com.wsyska.kmichalak.routegenerator.services.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me")
public class MeController {

    private final UserService userService;
    private final TokenService tokenService;

    public MeController(UserService userService, TokenService tokenService) {
        this.userService = userService;
        this.tokenService = tokenService;
    }

    @GetMapping
    public UserDto me(@AuthenticationPrincipal Jwt jwt) {
        return userService.get(tokenService.userId(jwt));
    }
}
