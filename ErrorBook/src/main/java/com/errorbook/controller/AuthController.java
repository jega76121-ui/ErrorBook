package com.errorbook.controller;

import com.errorbook.dto.AuthStatusDto;
import com.errorbook.dto.ChangePasswordRequest;
import com.errorbook.dto.LoginRequest;
import com.errorbook.exception.TooManyRequestsException;
import com.errorbook.exception.UnauthorizedException;
import com.errorbook.security.LoginAttemptService;
import com.errorbook.service.AdminAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService loginAttempts;
    private final AdminAccountService adminAccountService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AuthController(AuthenticationManager authenticationManager, LoginAttemptService loginAttempts,
                          AdminAccountService adminAccountService) {
        this.authenticationManager = authenticationManager;
        this.loginAttempts = loginAttempts;
        this.adminAccountService = adminAccountService;
    }

    @PostMapping("/login")
    public AuthStatusDto login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest,
                               HttpServletResponse httpResponse) {
        String username = request.username().trim();
        String key = username.toLowerCase() + "|" + httpRequest.getRemoteAddr();
        if (loginAttempts.isBlocked(key)) {
            throw new TooManyRequestsException("Too many failed attempts. Please wait 5 minutes and try again.");
        }
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, request.password()));
        } catch (AuthenticationException ex) {
            loginAttempts.recordFailure(key);
            log.warn("Failed admin login for '{}' from {}", username, httpRequest.getRemoteAddr());
            throw new UnauthorizedException("Invalid username or password.");
        }
        loginAttempts.recordSuccess(key);

        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
        log.info("Admin '{}' signed in.", authentication.getName());
        return new AuthStatusDto(true, authentication.getName());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return Map.of("message", "Signed out.");
    }

    @GetMapping("/me")
    public AuthStatusDto me() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean signedIn = authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        return new AuthStatusDto(signedIn, signedIn ? authentication.getName() : null);
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        adminAccountService.changePassword(authentication.getName(), request.currentPassword(), request.newPassword());
        return Map.of("message", "Password changed.");
    }
}
