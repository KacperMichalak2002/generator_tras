package com.wsyska.kmichalak.routegenerator.services;

import com.wsyska.kmichalak.routegenerator.entities.User;
import org.springframework.security.oauth2.jwt.Jwt;

public interface TokenService {

    String issue(User user);

    long userId(Jwt jwt);
}
