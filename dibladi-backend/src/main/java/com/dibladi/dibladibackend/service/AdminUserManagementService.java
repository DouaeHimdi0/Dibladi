package com.dibladi.dibladibackend.service;

import com.dibladi.dibladibackend.entity.User;
import com.dibladi.dibladibackend.enums.AccountStatus;
import com.dibladi.dibladibackend.enums.UserRole;
import com.dibladi.dibladibackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminUserManagementService {

    private final UserRepository userRepository;
    private final EmailService emailService;

    @Transactional
    public Map<String, String> suspend(Long userId, String administratorEmail, String reason) {
        User user = requireUser(userId);
        ensureNotSelf(user, administratorEmail);
        ensureNotLastActiveAdministrator(user);
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Le motif de suspension est obligatoire.");
        }
        if (reason.trim().length() > 1000) {
            throw new IllegalArgumentException("Le motif ne peut pas dépasser 1000 caractères.");
        }
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seul un compte actif peut être suspendu.");
        }

        user.setStatus(AccountStatus.SUSPENDED);
        user.setStatusReason(reason.trim());
        user.setStatusChangedAt(LocalDateTime.now());
        userRepository.save(user);
        emailService.sendAccountStatusEmail(user.getEmail(), true, user.getStatusReason());
        return statusResponse(user);
    }

    @Transactional
    public Map<String, String> reactivate(Long userId) {
        User user = requireUser(userId);
        if (user.getStatus() != AccountStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Seul un compte suspendu peut être réactivé.");
        }

        user.setStatus(AccountStatus.ACTIVE);
        user.setStatusReason(null);
        user.setStatusChangedAt(LocalDateTime.now());
        userRepository.save(user);
        emailService.sendAccountStatusEmail(user.getEmail(), false, null);
        return statusResponse(user);
    }

    @Transactional
    public Map<String, String> delete(Long userId, String administratorEmail) {
        User user = requireUser(userId);
        ensureNotSelf(user, administratorEmail);
        ensureNotLastActiveAdministrator(user);
        if (user.getStatus() == AccountStatus.DELETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte est déjà supprimé.");
        }

        user.setStatus(AccountStatus.DELETED);
        user.setStatusReason("Compte supprimé par un administrateur.");
        user.setStatusChangedAt(LocalDateTime.now());
        userRepository.save(user);
        return statusResponse(user);
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }

    private void ensureNotSelf(User user, String administratorEmail) {
        if (administratorEmail != null && user.getEmail().equalsIgnoreCase(administratorEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vous ne pouvez pas suspendre ou supprimer votre propre compte.");
        }
    }

    private void ensureNotLastActiveAdministrator(User user) {
        if (user.getRole() == UserRole.ADMIN
                && user.getStatus() == AccountStatus.ACTIVE
                && userRepository.findActiveAdministratorsForUpdate().size() <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le dernier administrateur actif ne peut pas être suspendu ou supprimé.");
        }
    }

    private Map<String, String> statusResponse(User user) {
        return Map.of("status", user.getStatus().name(), "message", "Le statut du compte a été mis à jour.");
    }
}
