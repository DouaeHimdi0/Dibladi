package com.dibladi.dibladibackend.service;

import com.dibladi.dibladibackend.dto.AuthResponse;
import com.dibladi.dibladibackend.entity.Client;
import com.dibladi.dibladibackend.entity.User;
import com.dibladi.dibladibackend.enums.AccountStatus;
import com.dibladi.dibladibackend.enums.UserRole;
import com.dibladi.dibladibackend.repository.ClientRepository;
import com.dibladi.dibladibackend.repository.UserRepository;
import com.dibladi.dibladibackend.security.JwtService;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class GoogleAuthService {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse authenticate(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("Le jeton Google est requis.");
        }

        GoogleUser googleUser;
        try {
            googleUser = RestClient.create()
                    .get()
                    .uri("https://www.googleapis.com/oauth2/v3/userinfo")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(GoogleUser.class);
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "La connexion Google n’a pas pu être vérifiée.");
        }

        if (googleUser == null || googleUser.email() == null || !Boolean.TRUE.equals(googleUser.emailVerified())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "L’adresse e-mail Google n’a pas pu être vérifiée.");
        }

        String email = googleUser.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email).orElseGet(() -> createGoogleClient(email, googleUser.name()));
        if (user.getStatus() != AccountStatus.ACTIVE) {
            String message = user.getStatus() == AccountStatus.DELETED
                    ? "Ce compte a été supprimé."
                    : "Votre compte a été suspendu. Contactez le support.";
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }

        return AuthResponse.builder()
                .token(jwtService.generateToken(user))
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }

    private User createGoogleClient(String email, String name) {
        String[] parts = name == null ? new String[0] : name.trim().split("\\s+", 2);
        User user = userRepository.save(User.builder()
                .email(email)
                .password(null)
                .role(UserRole.CLIENT)
                .status(AccountStatus.ACTIVE)
                .build());
        clientRepository.save(Client.builder()
                .user(user)
                .firstName(parts.length > 0 ? parts[0] : "")
                .lastName(parts.length > 1 ? parts[1] : "")
                .phone("")
                .build());
        return user;
    }

    private record GoogleUser(String email, String name,
                              @JsonProperty("email_verified") Boolean emailVerified) {
    }
}
