package com.vacances.webui.security;

import java.io.Serializable;

/**
 * Utilisateur connecté, conservé dans la session HTTP (le jeton JWT n'est jamais envoyé au navigateur).
 * Les méthodes getX / isX permettent à Thymeleaf de lire ${user.role}, ${user.staff}, etc.
 */
public record SessionUser(String token, Long id, String nom, String prenom, String email, String role,
                          Long agenceId)
        implements Serializable {

    public Long getId() {
        return id;
    }

    public String getRole() {
        return role;
    }

    public Long getAgenceId() {
        return agenceId;
    }

    public boolean isAgent() {
        return "AGENT".equals(role);
    }

    public String getPrenom() {
        return prenom;
    }

    public String getNom() {
        return nom;
    }

    public String getEmail() {
        return email;
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    public boolean isStaff() {
        return "ADMIN".equals(role) || "AGENT".equals(role);
    }
}
