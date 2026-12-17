package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
public class AuthController {

    private final ApiClient api;

    public AuthController(ApiClient api) {
        this.api = api;
    }

    @GetMapping("/connexion")
    public String formulaireConnexion(HttpSession session, @RequestParam(required = false) String expiree, Model model) {
        model.addAttribute("pleinEcran", true);
        if (session.getAttribute("user") != null) {
            return "redirect:/";
        }
        if (expiree != null) {
            model.addAttribute("erreur", "Votre session a expiré. Reconnectez-vous.");
        }
        return "connexion";
    }

    @PostMapping("/connexion")
    public String connecter(@RequestParam String email, @RequestParam String motDePasse, HttpServletRequest req) {
        Map<String, Object> reponse = api.post("/api/auth/login",
                Map.of("email", email.trim(), "motDePasse", motDePasse));
        return ouvrirSession(reponse, req);
    }

    @GetMapping("/inscription")
    public String formulaireInscription(HttpSession session, Model model) {
        model.addAttribute("pleinEcran", true);
        return session.getAttribute("user") != null ? "redirect:/" : "inscription";
    }

    @PostMapping("/inscription")
    public String inscrire(@RequestParam String nom, @RequestParam String prenom, @RequestParam String email,
                           @RequestParam String motDePasse, @RequestParam(required = false) String telephone,
                           HttpServletRequest req) {
        Map<String, Object> corps = new java.util.HashMap<>();
        corps.put("nom", nom.trim());
        corps.put("prenom", prenom.trim());
        corps.put("email", email.trim());
        corps.put("motDePasse", motDePasse);
        if (telephone != null && !telephone.isBlank()) {
            corps.put("telephone", telephone.trim());
        }
        return ouvrirSession(api.post("/api/auth/register", corps), req);
    }

    @PostMapping("/deconnexion")
    public String deconnecter(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @SuppressWarnings("unchecked")
    private String ouvrirSession(Map<String, Object> reponse, HttpServletRequest req) {
        Map<String, Object> u = (Map<String, Object>) reponse.get("utilisateur");
        SessionUser user = new SessionUser(
                (String) reponse.get("token"),
                ((Number) u.get("id")).longValue(),
                (String) u.get("nom"), (String) u.get("prenom"),
                (String) u.get("email"), String.valueOf(u.get("role")),
                u.get("agenceId") instanceof Number n ? n.longValue() : null);
        req.getSession(true);
        req.changeSessionId(); // nouvel identifiant de session après connexion (anti fixation de session)
        req.getSession().setAttribute("user", user);
        return switch (user.role()) {
            case "ADMIN", "AGENT" -> "redirect:/gestion";
            case "PROPRIETAIRE" -> "redirect:/proprio";
            default -> "redirect:/";
        };
    }
}
