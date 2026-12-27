package org.example.appapi.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.appapi.dto.request.SignInRequest;
import org.example.appapi.dto.request.SignUpRequest;
import org.example.appapi.dto.response.SignInResponse;
import org.example.appapi.exceptions.ErrorCode;
import org.example.appapi.exceptions.WebException;
import org.example.appapi.model.Role;
import org.example.appapi.model.User;
import org.example.appapi.repositories.RoleRepository;
import org.example.appapi.repositories.UserRepository;
import org.example.appapi.security.JwtService;
import org.example.appapi.services.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional(noRollbackFor = WebException.class)
    public SignInResponse login(SignInRequest request) {
        String username = request.getUsername().trim();


        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new WebException(ErrorCode.INVALID_CREDENTIALS));

        if (!Set.of(1, 2, 3).contains(user.getRole().getId())) {
            throw new WebException(ErrorCode.FORBIDDEN, "You don't have permission to log in");
        }

        if (!user.isActive()) {
            throw new WebException(ErrorCode.FORBIDDEN, "Account is disabled");
        }

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new WebException(ErrorCode.FORBIDDEN, "Account is temporarily locked. Try again later");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
                user.setFailedLoginAttempts(0);
                userRepository.save(user);
                throw new WebException(ErrorCode.FORBIDDEN, "Account is temporarily locked. Try again later");
            }
            userRepository.save(user);
            throw new WebException(ErrorCode.INVALID_CREDENTIALS);
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        String token = jwtService.generateToken(user);
        return SignInResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .username(user.getUsername())
                .build();
    }

    @Override
    public SignInResponse register(SignUpRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : null;

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new WebException(ErrorCode.DUPLICATE_DATA, "username already exists");
        }
        if (email != null && !email.isBlank() && userRepository.existsByEmailIgnoreCase(email)) {
            throw new WebException(ErrorCode.DUPLICATE_DATA, "email already exists");
        }

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new WebException(ErrorCode.NOT_FOUND, "role " + request.getRoleId()));

        User user = new User();
        user.setRole(role);
        user.setUsername(username);
        user.setEmail((email == null || email.isBlank()) ? null : email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());
        user.setActive(true);
        user.setTokenVersion(0);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        User saved = userRepository.save(user);

        String token = jwtService.generateToken(saved);
        return SignInResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .username(saved.getUsername())
                .build();
    }

    @Override
    public void logout(String username) {
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new WebException(ErrorCode.NOT_FOUND, "user"));

        int current = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
        user.setTokenVersion(current + 1); // invalidates all existing JWTs for this user
        userRepository.save(user);
    }
}
