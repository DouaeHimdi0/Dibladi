package com.dibladi.dibladibackend.controller;

import com.dibladi.dibladibackend.dto.AuthRequest;
import com.dibladi.dibladibackend.dto.AuthResponse;
import com.dibladi.dibladibackend.dto.ClientRegisterRequest;
import com.dibladi.dibladibackend.dto.VendorRegisterRequest;
import com.dibladi.dibladibackend.dto.ForgotPasswordRequest;
import com.dibladi.dibladibackend.dto.ResetPasswordRequest;
import com.dibladi.dibladibackend.service.PasswordResetService;
import com.dibladi.dibladibackend.service.GoogleAuthService;
import com.dibladi.dibladibackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final PasswordResetService passwordResetService;
    private final GoogleAuthService googleAuthService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> authenticate(@RequestBody AuthRequest request) {
        AuthResponse response = userService.authenticate(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<java.util.Map<String, String>> forgotPassword(
            @RequestBody ForgotPasswordRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        passwordResetService.requestReset(request.getEmail(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(java.util.Map.of("message", PasswordResetService.GENERIC_MESSAGE));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<java.util.Map<String, String>> resetPassword(
            @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.getToken(), request.getPassword());
        return ResponseEntity.ok(java.util.Map.of("message", "Votre mot de passe a été modifié."));
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponse> authenticateWithGoogle(@RequestBody java.util.Map<String, String> request) {
        return ResponseEntity.ok(googleAuthService.authenticate(request.get("accessToken")));
    }

    /**
     * Inscription client : crée le compte User + le profil Client lié.
     */
    @PostMapping("/register/client")
    public ResponseEntity<Object> registerClient(@Valid @RequestBody ClientRegisterRequest request) {
        try {
            String message = userService.registerClient(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(java.util.Map.of("message", message));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(java.util.Map.of("error", ex.getMessage()));
        }
    }

    /**
     * Inscription vendeur : crée une VendorRequest avec status = PENDING.
     * Aucun compte User/Vendor n'est créé ici — l'approbation admin le fera.
     */
    @PostMapping("/register/vendor")
    public ResponseEntity<Object> registerVendor(@Valid @RequestBody VendorRegisterRequest request) {
        try {
            String message = userService.registerVendorRequest(request);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(java.util.Map.of("message", message));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(java.util.Map.of("error", ex.getMessage()));
        }
    }
}
