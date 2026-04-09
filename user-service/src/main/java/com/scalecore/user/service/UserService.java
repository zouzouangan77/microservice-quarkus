package com.scalecore.user.service;

import com.scalecore.user.User;
import com.scalecore.user.dto.PagedResponse;
import javax.enterprise.context.ApplicationScoped;
import javax.transaction.Transactional;
import javax.ws.rs.BadRequestException;
import javax.ws.rs.ForbiddenException;
import javax.ws.rs.NotFoundException;
import java.util.List;


@ApplicationScoped
public class UserService {

    @Transactional
    public UserResponse getById(UUID id) {
        User user = User.findByIdOptional(id)
                .<NotFoundException>orElseThrow(() ->
                        new NotFoundException("Utilisateur introuvable : " + id));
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
        User target = User.findByIdOptional(targetId)
                .<NotFoundException>orElseThrow(() ->
                        new NotFoundException("Utilisateur introuvable : " + targetId));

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

        User user = User.findByIdOptional(targetId)
                .<NotFoundException>orElseThrow(() ->
                        new NotFoundException("Utilisateur introuvable"));

        user.active = false; // soft delete — on ne supprime jamais
    }
}