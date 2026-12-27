package org.example.appapi.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.appapi.dto.request.SignInRequest;
import org.example.appapi.dto.request.SignUpRequest;
import org.example.appapi.dto.response.BaseResponse;
import org.example.appapi.exceptions.ErrorCode;
import org.example.appapi.exceptions.WebException;
import org.example.appapi.model.User;
import org.example.appapi.repositories.UserRepository;
import org.example.appapi.services.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    @PostMapping("/login")
    public ResponseEntity<BaseResponse> login(@Valid @RequestBody SignInRequest request) {
        log.info("Login Request {}", request);

        return ResponseEntity.ok(BaseResponse.success(
                "Login success",
                "ចូលប្រើប្រាស់ជោគជ័យ",
                authService.login(request)));
    }

    @PostMapping("/register")
    public ResponseEntity<BaseResponse> register(@Valid @RequestBody SignUpRequest request) {
        log.info("Request Register {}", request);
        return ResponseEntity.ok(BaseResponse.success(
                "Register success",
                "ចុះឈ្មោះជោគជ័យ",
                authService.register(request)));
    }

    @GetMapping("/me")
    public ResponseEntity<BaseResponse> me(Authentication authentication) {
        // authentication.getName() = username from the validated JWT
        User user = userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new WebException(ErrorCode.NOT_FOUND, "user"));

        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("fullName", user.getFullName());
        data.put("email", user.getEmail());
        data.put("phone", user.getPhone());
        data.put("role", user.getRole() != null ? user.getRole().getName() : null);
        data.put("active", user.isActive());

        return ResponseEntity.ok(BaseResponse.success(
                "Get profile success",
                "ទទួលបានព័ត៌មានគណនីជោគជ័យ",
                data));
    }

    @PostMapping("logout")
    public ResponseEntity<BaseResponse> logout(Authentication authentication) {
        authService.logout(authentication.getName());

        return ResponseEntity.ok(BaseResponse.success(
                "Logout Success",
                "",
                authentication.getName()
        ));

    }

}
