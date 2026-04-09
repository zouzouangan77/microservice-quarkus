package com.scalecore.user.service;

import com.scalecore.user.dto.PagedResponse;
import com.scalecore.user.dto.UpdateUserRequest;
import com.scalecore.user.dto.UserResponse;
import com.scalecore.user.entity.User;
import com.scalecore.user.entity.UserProfile;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import java.util.UUID;
@ApplicationScoped
public class UserService {

    private User findUserByIdOrThrow(UUID id) {
        return User.find("id", id)
                .firstResultOptional()
                .map(User.class::cast)
                .orElseThrow(() -> new NotFoundException("Utilisateur introuvable : " + id));
    }

    @Transactional
    public UserResponse getById(UUID id) {
        User user = findUserByIdOrThrow(id);
        return UserResponse.from(user);
    }

    @Transactional
    public PagedResponse<UserResponse> listUsers(int page, int size) {
        // Validation silencieuse des bornes
        page = Math.max(0, page);
        size = Math.min(Math.max(1, size), 100); // max 100 par page

        List<UserResponse> data = User.findAllActive()
                .page(page, size)
                .list()
                .stream()
                .map(UserResponse::from)
                .toList();

        long total = User.countActive();
        return PagedResponse.of(data, total, page, size);
    }

    @Transactional
    public UserResponse updateUser(UUID targetId, UUID requesterId,
                                   String requesterRole, UpdateUserRequest req) {
        User target = findUserByIdOrThrow(targetId);

        // Règle : un USER ne peut modifier que son propre profil
        boolean isSelf  = targetId.equals(requesterId);
        boolean isAdmin = "ADMIN".equals(requesterRole);

        if (!isSelf && !isAdmin) {
            throw new ForbiddenException("Accès refusé");
        }

        // Mise à jour des champs non-null uniquement (PATCH semantics)
        if (req.name != null) target.name = req.name.trim();

        // Initialiser le profil si inexistant
        if (target.profile == null) {
            target.profile = new UserProfile();
            target.profile.user = target;
        }
        if (req.bio      != null) target.profile.bio      = req.bio;
        if (req.phone    != null) target.profile.phone    = req.phone;
        if (req.avatarUrl != null) target.profile.avatarUrl = req.avatarUrl;
        if (req.timezone != null) target.profile.timezone = req.timezone;

        // Panache : pas besoin d'appeler save() — dirty tracking automatique
        return UserResponse.from(target);
    }

    @Transactional
    public void deactivateUser(UUID targetId, UUID requesterId, String requesterRole) {
        // Seul un ADMIN peut désactiver un compte
        if (!"ADMIN".equals(requesterRole)) {
            throw new ForbiddenException("Réservé aux administrateurs");
        }
        // Empêcher l'auto-désactivation
        if (targetId.equals(requesterId)) {
            throw new BadRequestException("Vous ne pouvez pas désactiver votre propre compte");
        }

        User user = findUserByIdOrThrow(targetId);

        user.active = false; // soft delete — on ne supprime jamais
    }
}