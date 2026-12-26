package com.MoonCrest.journalApp.Controller;

import com.MoonCrest.journalApp.Entity.User;
import com.MoonCrest.journalApp.service.JwtService;
import com.MoonCrest.journalApp.service.UserService;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.MoonCrest.journalApp.dto.RegisterRequest;
import jakarta.validation.Valid;
import com.MoonCrest.journalApp.Entity.Role;
import com.MoonCrest.journalApp.dto.ApiErrorResponse;
import com.MoonCrest.journalApp.exception.InvalidRefreshTokenException;

import com.MoonCrest.journalApp.dto.LoginRequest;
import com.MoonCrest.journalApp.dto.LoginResponse;
import com.MoonCrest.journalApp.dto.RefreshTokenRequest;
import com.MoonCrest.journalApp.Entity.RefreshToken;
import com.MoonCrest.journalApp.service.RefreshTokenService;
import org.springframework.http.HttpStatus;
import io.swagger.v3.oas.annotations.tags.Tag;


@RestController
@RequestMapping({"/auth", "/api/v1/auth"})
@Tag(name = "Authentication", description = "Registration and token lifecycle")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthController(
            UserService userService,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenService refreshTokenService) {

        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest servletRequest) {

        if (userService.findByUserName(request.getUserName()) != null) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(ApiErrorResponse.of(
                            HttpStatus.CONFLICT,
                            "Username already exists",
                            servletRequest.getRequestURI()
                    ));
        }

        User user = new User();

        user.setUserName(request.getUserName());
        user.setPassword(request.getPassword());

        // Public registration can create USER only
        user.setRole(Role.USER);

        userService.saveEntry(user);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body("User registered successfully");
    }



    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.getUserName(),
                                request.getPassword()
                        )
                );

        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        String token = jwtService.generateToken(userDetails);
        RefreshToken refreshToken =
                refreshTokenService.create(userDetails.getUsername());

        return ResponseEntity.ok(
                new LoginResponse(
                        token,
                        refreshTokenService.rawToken(refreshToken),
                        jwtService.getExpirationSeconds()
                )
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {

        RefreshToken refreshToken =
                refreshTokenService.rotate(
                        request.getRefreshToken()
                );

        com.MoonCrest.journalApp.Entity.User user =
                userService.findByUserName(
                        refreshToken.getUserName()
                );

        if (user == null) {
            throw new InvalidRefreshTokenException();
        }

        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername(user.getUserName())
                        .password(user.getPassword())
                        .roles(user.getRole().name())
                        .build();

        String accessToken =
                jwtService.generateToken(userDetails);

        return ResponseEntity.ok(
                new LoginResponse(
                        accessToken,
                        refreshTokenService.rawToken(refreshToken),
                        jwtService.getExpirationSeconds()
                )
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody RefreshTokenRequest request) {

        refreshTokenService.revoke(request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }
}