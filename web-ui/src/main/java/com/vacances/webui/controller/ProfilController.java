package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.security.SessionUser;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

/** Mon profil : modification des informations personnelles et du mot de passe (tous les rôles). */
@Controller
public class ProfilController {

    private final ApiClient api;

    public ProfilController(ApiClient api) {
        this.api = api;
    }

    @GetMapping("/profil")
    public String profil(Model model) {
        model.addAttribute("profil", api.objet("/api/auth/me"));
        return "profil";
    }

    @PostMapping("/profil")
    public String modifier(@RequestParam String prenom, @RequestParam String nom,
                           @RequestParam(required = false) String telephone,
                           HttpSession session, RedirectAttributes flash) {
        Map<String, Object> corps = new HashMap<>();
        corps.put("prenom", prenom.trim());
        corps.put("nom", nom.trim());
        corps.put("telephone", telephone == null || telephone.isBlank() ? null : telephone.trim());
        Map<String, Object> maj = api.put("/api/auth/me", corps);

        // Le nom affiché dans le menu doit suivre la modification
        SessionUser u = (SessionUser) session.getAttribute("user");
        session.setAttribute("user", new SessionUser(u.token(), u.id(), String.valueOf(maj.get("nom")),
                String.valueOf(maj.get("prenom")), u.email(), u.role(), u.agenceId()));
        flash.addFlashAttribute("ok", "Vos informations ont été mises à jour.");
        return "redirect:/profil";
    }

    @PostMapping("/profil/mot-de-passe")
    public String motDePasse(@RequestParam String ancien, @RequestParam String nouveau,
                             @RequestParam String confirmation, RedirectAttributes flash) {
        if (!nouveau.equals(confirmation)) {
            flash.addFlashAttribute("erreur", "La confirmation ne correspond pas au nouveau mot de passe.");
            return "redirect:/profil";
        }
        api.put("/api/auth/me/password", Map.of("ancienMotDePasse", ancien, "nouveauMotDePasse", nouveau));
        flash.addFlashAttribute("ok", "Mot de passe modifié. Utilisez-le à votre prochaine connexion.");
        return "redirect:/profil";
    }
}
