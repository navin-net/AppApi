package org.example.appapi.services;

import org.example.appapi.dto.request.SignInRequest;
import org.example.appapi.dto.request.SignUpRequest;
import org.example.appapi.dto.response.SignInResponse;

public interface AuthService {
    SignInResponse login(SignInRequest request);
    SignInResponse register(SignUpRequest request);
    void logout(String username);
}
