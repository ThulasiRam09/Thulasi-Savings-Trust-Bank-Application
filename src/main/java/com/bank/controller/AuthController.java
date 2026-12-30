package com.bank.controller;

import com.bank.dto.AuthLoginRequestDTO;
import com.bank.dto.ChangePasswordRequestDTO;
import com.bank.dto.CustomerSessionDTO;
import com.bank.dto.ForgotPasswordRequestDTO;
import com.bank.dto.ProfileUpdateRequestDTO;
import com.bank.dto.RegisterRequestDTO;
import com.bank.dto.ResetPasswordRequestDTO;
import com.bank.security.CustomerPrincipal;
import com.bank.service.AuthService;
import com.bank.service.CustomerProfilePhotoService;
import com.bank.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final CustomerProfilePhotoService profilePhotoService;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    public AuthController(AuthService authService,
                          PasswordResetService passwordResetService,
                          CustomerProfilePhotoService profilePhotoService,
                          SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.profilePhotoService = profilePhotoService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @PostMapping("/register")
    public ResponseEntity<CustomerSessionDTO> register(
            @Valid @RequestBody RegisterRequestDTO request,
            HttpServletRequest servletRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(request, servletRequest.getRemoteAddr()));
    }

    @PostMapping("/login")
    public ResponseEntity<CustomerSessionDTO> login(
            @Valid @RequestBody AuthLoginRequestDTO request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        AuthService.LoginResult result = authService.login(request, servletRequest);
        servletRequest.getSession(true);
        servletRequest.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(result.authentication());
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, servletRequest, servletResponse);
        return ResponseEntity.ok(result.session());
    }

    @PostMapping("/forgot-password")
    public Map<String, Object> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequestDTO request,
            HttpServletRequest servletRequest) {
        return passwordResetService.requestReset(request, servletRequest.getRemoteAddr());
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDTO request,
            HttpServletRequest servletRequest) {
        return passwordResetService.resetPassword(request, servletRequest.getRemoteAddr());
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @Valid @RequestBody ChangePasswordRequestDTO request,
            HttpServletRequest servletRequest) {
        authService.changePassword(principal, request, servletRequest.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    @GetMapping("/me")
    public CustomerSessionDTO currentSession(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        return authService.currentSession(principal);
    }

    @PatchMapping("/profile")
    public CustomerSessionDTO updateProfile(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @Valid @RequestBody ProfileUpdateRequestDTO request) {
        return authService.updateProfile(principal, request);
    }

    @PutMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomerSessionDTO uploadProfilePhoto(
            @AuthenticationPrincipal CustomerPrincipal principal,
            @RequestPart("file") MultipartFile file) {
        profilePhotoService.save(principal.getId(), file);
        return authService.currentSession(principal);
    }

    @GetMapping("/profile/photo")
    public ResponseEntity<byte[]> profilePhoto(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        var photo = profilePhotoService.get(principal.getId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.getImageData());
    }

    @DeleteMapping("/profile/photo")
    public ResponseEntity<Void> deleteProfilePhoto(
            @AuthenticationPrincipal CustomerPrincipal principal) {
        profilePhotoService.delete(principal.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response,
                                       Authentication authentication) {
        logoutHandler.logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }
}
