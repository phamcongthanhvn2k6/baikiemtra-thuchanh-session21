package com.example.base_spring_boot.controllers;

import com.example.base_spring_boot.exceptions.TokenRefreshException;
import com.example.base_spring_boot.models.dtos.req.LoginReq;
import com.example.base_spring_boot.models.dtos.req.RegisterReq;
import com.example.base_spring_boot.models.dtos.req.TokenRefreshRequest;
import com.example.base_spring_boot.models.dtos.res.JwtRes;
import com.example.base_spring_boot.models.dtos.res.TokenRefreshResponse;
import com.example.base_spring_boot.models.entities.RefreshToken;
import com.example.base_spring_boot.models.entities.User;
import com.example.base_spring_boot.models.repositories.IUserRepository;
import com.example.base_spring_boot.models.repositories.IRefreshTokenRepository;
import com.example.base_spring_boot.models.services.IAuthService;
import com.example.base_spring_boot.models.services.IRefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.example.base_spring_boot.security.principal.MyUserDetails;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class AuthServiceTest {

    @Autowired
    private IAuthService authService;

    @Autowired
    private IRefreshTokenService refreshTokenService;

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private IRefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    public void setup() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    public void testAuthFlow() {
        // 1. Register
        RegisterReq registerReq = new RegisterReq("Test User", "testuser", "password123");
        authService.register(registerReq);

        User user = userRepository.findByUsername("testuser").orElse(null);
        assertNotNull(user);
        assertEquals("Test User", user.getFullName());

        // 2. Login
        LoginReq loginReq = new LoginReq("testuser", "password123");
        JwtRes jwtRes = authService.login(loginReq);
        assertNotNull(jwtRes.getAccessToken());
        assertNotNull(jwtRes.getRefreshToken());
        assertEquals("Test User", jwtRes.getFullName());

        // Verify Refresh Token in DB
        Optional<RefreshToken> tokenOpt = refreshTokenService.findByToken(jwtRes.getRefreshToken());
        assertTrue(tokenOpt.isPresent());
        assertEquals(user.getId(), tokenOpt.get().getUser().getId());

        // 3. Refresh Token
        TokenRefreshRequest refreshRequest = new TokenRefreshRequest(jwtRes.getRefreshToken());
        TokenRefreshResponse refreshResponse = authService.refreshToken(refreshRequest);
        assertNotNull(refreshResponse.getAccessToken());
        assertEquals(jwtRes.getRefreshToken(), refreshResponse.getRefreshToken());

        // 4. Logout
        // Setup Security Context
        MyUserDetails userDetails = MyUserDetails.builder()
                .user(user)
                .authorities(Collections.emptyList())
                .build();
        Authentication auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);

        authService.logout();

        // Verify Refresh Token deleted
        assertTrue(refreshTokenRepository.findAll().isEmpty());
    }

    @Test
    public void testExpiredTokenException() {
        RegisterReq registerReq = new RegisterReq("Test User", "testuser", "password123");
        authService.register(registerReq);
        User user = userRepository.findByUsername("testuser").orElseThrow();

        RefreshToken expiredToken = refreshTokenService.createRefreshToken(user.getId());
        // Manually expire the token
        expiredToken.setExpiryDate(java.time.Instant.now().minusSeconds(10));
        refreshTokenRepository.save(expiredToken);

        assertThrows(TokenRefreshException.class, () -> {
            refreshTokenService.verifyExpiration(expiredToken);
        });
    }
}
