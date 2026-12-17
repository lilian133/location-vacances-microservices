package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

/** Données disponibles dans toutes les pages : utilisateur connecté, jeton CSRF, notifications non lues. */
@ControllerAdvice
public class ModelAdvice {

    private static final SecureRandom ALEA = new SecureRandom();

    private final ApiClient api;

    public ModelAdvice(ApiClient api) {
        this.api = api;
    }

    @ModelAttribute("user")
    public SessionUser user(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute("user");
    }

    @ModelAttribute("csrf")
    public String csrf(HttpServletRequest req) {
        HttpSession session = req.getSession();
        String jeton = (String) session.getAttribute("csrf");
        if (jeton == null) {
            byte[] octets = new byte[32];
            ALEA.nextBytes(octets);
            jeton = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
            session.setAttribute("csrf", jeton);
        }
        return jeton;
    }

    /** Chemin de la page courante : sert à surligner l'entrée active du menu latéral. */
    @ModelAttribute("chemin")
    public String chemin(HttpServletRequest req) {
        return req.getRequestURI();
    }

    @ModelAttribute("nonLues")
    public int nonLues(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (!"GET".equals(req.getMethod()) || session == null
                || !(session.getAttribute("user") instanceof SessionUser u) || !"CLIENT".equals(u.getRole())) {
            return 0;
        }
        try {
            Map<String, Object> r = api.objet("/api/notifications/non-lues/count");
            return r == null ? 0 : ((Number) r.getOrDefault("nonLues", 0)).intValue();
        } catch (RuntimeException e) {
            return 0; // une panne de notifications ne doit jamais casser une page
        }
    }
}
