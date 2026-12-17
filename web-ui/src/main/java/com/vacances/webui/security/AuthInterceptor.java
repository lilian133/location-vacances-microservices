package com.vacances.webui.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Trois contrôles à chaque requête : en-têtes de sécurité, jeton anti-CSRF sur les POST, contrôle d'accès par rôle.
 * Le contrôle réel des droits reste fait par la gateway et les services : ceci évite seulement d'afficher des pages interdites.
 */
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");
        res.setHeader("Referrer-Policy", "same-origin");
        res.setHeader("Content-Security-Policy",
                "default-src 'self'; "
                        + "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net https://fonts.googleapis.com; "
                        + "script-src 'self' https://cdn.jsdelivr.net; img-src 'self' https: data: blob:; "
                        + "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com; "
                        + "frame-ancestors 'none'; form-action 'self'");

        HttpSession session = req.getSession(false);

        // Protection CSRF : tout POST doit porter le jeton de la session
        if ("POST".equals(req.getMethod())) {
            String attendu = session == null ? null : (String) session.getAttribute("csrf");
            String recu = req.getParameter("_csrf");
            if (attendu == null || recu == null || !MessageDigest.isEqual(
                    attendu.getBytes(StandardCharsets.UTF_8), recu.getBytes(StandardCharsets.UTF_8))) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN, "Jeton CSRF invalide");
                return false;
            }
        }

        String chemin = req.getRequestURI();
        String roleRequis = roleRequis(chemin, req.getMethod());
        if (roleRequis == null) {
            return true;
        }
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute("user");
        if (user == null) {
            res.sendRedirect("/connexion");
            return false;
        }
        boolean autorise = switch (roleRequis) {
            case "AUTH" -> true;
            case "STAFF" -> user.isStaff();
            default -> roleRequis.equals(user.role());
        };
        if (!autorise) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Accès refusé");
            return false;
        }
        return true;
    }

    private String roleRequis(String chemin, String methode) {
        // Créer, modifier ou supprimer une agence : réservé au siège (administrateur)
        if (chemin.startsWith("/gestion/agences") && ("POST".equals(methode) || chemin.endsWith("/modifier"))) {
            return "ADMIN";
        }
        if (chemin.startsWith("/profil") || chemin.startsWith("/reservations") || chemin.startsWith("/sejours")) {
            return "AUTH";
        }
        if (chemin.startsWith("/client")) {
            return "CLIENT";
        }
        if (chemin.startsWith("/proprio")) {
            return "PROPRIETAIRE";
        }
        if (chemin.startsWith("/gestion")) {
            return "STAFF";
        }
        if (chemin.startsWith("/admin")) {
            return "ADMIN";
        }
        return null;
    }
}
