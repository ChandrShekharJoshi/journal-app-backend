package com.MoonCrest.journalApp.Controller;

import com.MoonCrest.journalApp.Entity.User;
import com.MoonCrest.journalApp.dto.UpdateUserRequest;
import com.MoonCrest.journalApp.dto.UserResponse;
import com.MoonCrest.journalApp.dto.ApiErrorResponse;
import com.MoonCrest.journalApp.service.JournalEntryService;
import com.MoonCrest.journalApp.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping({"/user", "/api/v1/user"})
@Tag(name = "Users", description = "User profile and administration")
public class UserController {

    private final UserService userService;
    private final JournalEntryService journalEntryService;

    public UserController(
            UserService userService,
            JournalEntryService journalEntryService) {
        this.userService = userService;
        this.journalEntryService = journalEntryService;
    }

    @GetMapping("/all")
    public List<UserResponse> getAllUser() {
        return userService.getAll()
                .stream()
                .map(user -> new UserResponse(
                        user.getUserName(),
                        user.getRole()
                ))
                .toList();
    }

    @PostMapping("/save")
    public ResponseEntity<?> createUser(
            @Valid @RequestBody User user,
            HttpServletRequest servletRequest) {

        if (user.getUserName() == null
                || user.getUserName().isBlank()
                || user.getPassword() == null
                || user.getPassword().isBlank()) {
            return ResponseEntity
                    .badRequest()
                    .body(ApiErrorResponse.of(
                            HttpStatus.BAD_REQUEST,
                            "Username and password are required",
                            servletRequest.getRequestURI()
                    ));
        }

        if (userService.findByUserName(user.getUserName()) != null) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(ApiErrorResponse.of(
                            HttpStatus.CONFLICT,
                            "Username already exists",
                            servletRequest.getRequestURI()
                    ));
        }

        user.setRole(
                com.MoonCrest.journalApp.Entity.Role.USER
        );

        userService.saveEntry(user);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new UserResponse(
                        user.getUserName(),
                        user.getRole()
                ));
    }

    @PutMapping("/username/{username}")
    public ResponseEntity<?> updateUser(
            @Valid @RequestBody UpdateUserRequest request,
            @PathVariable String username,
            HttpServletRequest servletRequest) {

        String authenticatedUsername =
                getAuthenticatedUsername();

        if (!authenticatedUsername.equals(username)) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(ApiErrorResponse.of(
                            HttpStatus.FORBIDDEN,
                            "You can update only your own account",
                            servletRequest.getRequestURI()
                    ));
        }

        User userInDb =
                userService.findByUserName(username);

        if (userInDb == null) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ApiErrorResponse.of(
                            HttpStatus.NOT_FOUND,
                            "User not found",
                            servletRequest.getRequestURI()
                    ));
        }

        if (request.getUserName() != null
                && !request.getUserName().isBlank()) {

            if (!request.getUserName().equals(username)
                    && userService.findByUserName(
                            request.getUserName()) != null) {
                return ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .body(ApiErrorResponse.of(
                                HttpStatus.CONFLICT,
                                "Username already exists",
                                servletRequest.getRequestURI()
                        ));
            }

            userInDb.setUserName(request.getUserName());
            journalEntryService.renameOwnerEntries(
                    username,
                    request.getUserName()
            );
        }

        if (request.getPassword() != null
                && !request.getPassword().isBlank()) {

            userInDb.setPassword(request.getPassword());
        }

        userService.saveEntry(userInDb);

        return ResponseEntity.ok(
                new UserResponse(
                        userInDb.getUserName(),
                        userInDb.getRole()
                )
        );
    }

    private String getAuthenticatedUsername() {
        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();
        return authentication.getName();
    }
}