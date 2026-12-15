package com.wsyska.kmichalak.routegenerator.services;

import com.wsyska.kmichalak.routegenerator.dto.AuthResponse;
import com.wsyska.kmichalak.routegenerator.dto.LoginRequest;
import com.wsyska.kmichalak.routegenerator.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
