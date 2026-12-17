package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import com.vacances.webui.util.Pages;
import com.vacances.webui.util.Texte;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final List<String> ROLES = List.of("ADMIN", "AGENT", "PROPRIETAIRE", "CLIENT");

    private final ApiClient api;
    private final Libelles libelles;

    public AdminController(ApiClient api, Libelles libelles) {
        this.api = api;
        this.libelles = libelles;
    }

    @GetMapping("/utilisateurs")
    public String utilisateurs(@RequestParam(required = false) String q, @RequestParam(required = false) String role,
                               @RequestParam(required = false) String etat, @RequestParam(defaultValue = "1") int page,
                               Model model) {
        List<Map<String, Object>> liste = api.liste("/api/users").stream()
                .filter(u -> Texte.contient(q, u.get("nom"), u.get("prenom"), u.get("email"), u.get("telephone"), u.get("id")))
                .filter(u -> role == null || role.isBlank() || role.equals(u.get("role")))
                .filter(u -> etat == null || etat.isBlank() || ("actif".equals(etat) == Boolean.TRUE.equals(u.get("actif"))))
                .toList();
        Map<String, Object> f = GestionController.filtre("q", q, "role", role, "etat", etat);
        model.addAttribute("p", Pages.paginer(liste, page, 8, "/admin/utilisateurs", f));
        model.addAttribute("f", f);
        model.addAttribute("agences", api.liste("/api/agences"));
        model.addAttribute("roles", ROLES);
        return "admin/utilisateurs";
    }

    @PostMapping("/utilisateurs")
    public String creer(@RequestParam String nom, @RequestParam String prenom, @RequestParam String email,
                        @RequestParam String motDePasse, @RequestParam(required = false) String telephone,
                        @RequestParam String role, @RequestParam(required = false) Long agenceId,
                        RedirectAttributes flash) {
        Map<String, Object> corps = new HashMap<>();
        corps.put("nom", nom.trim());
        corps.put("prenom", prenom.trim());
        corps.put("email", email.trim());
        corps.put("motDePasse", motDePasse);
        corps.put("role", role);
        if (telephone != null && !telephone.isBlank()) {
            corps.put("telephone", telephone.trim());
        }
        if (agenceId != null) {
            corps.put("agenceId", agenceId);
        }
        Map<String, Object> u = api.post("/api/users", corps);
        flash.addFlashAttribute("ok", "Compte créé.");
        return "redirect:/admin/utilisateurs/" + u.get("id");
    }

    @GetMapping("/utilisateurs/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Map<String, Object> u = api.objet("/api/users/" + id);
        model.addAttribute("u", u);
        if (u.get("agenceId") != null) {
            try {
                model.addAttribute("agence", api.objet("/api/agences/" + u.get("agenceId")));
            } catch (ApiException e) {
                model.addAttribute("agence", null);
            }
        }
        if ("CLIENT".equals(u.get("role"))) {
            List<Map<String, Object>> reservations = api.liste("/api/reservations").stream()
                    .filter(r -> String.valueOf(r.get("clientId")).equals(String.valueOf(id))).toList();
            model.addAttribute("reservations", reservations);
            model.addAttribute("titres", libelles.titresAnnonces(Libelles.ids(reservations, "annonceId")));
        }
        if ("PROPRIETAIRE".equals(u.get("role"))) {
            try {
                model.addAttribute("proprietaire", api.objet("/api/proprietaires/par-utilisateur/" + id));
            } catch (ApiException e) {
                model.addAttribute("proprietaire", null);
            }
        }
        return "admin/utilisateur-detail";
    }

    @GetMapping("/utilisateurs/{id}/modifier")
    public String formulaire(@PathVariable Long id, Model model) {
        model.addAttribute("u", api.objet("/api/users/" + id));
        model.addAttribute("agences", api.liste("/api/agences"));
        model.addAttribute("roles", ROLES);
        return "admin/utilisateur-form";
    }

    @PostMapping("/utilisateurs/{id}/modifier")
    public String modifier(@PathVariable Long id, @RequestParam String nom, @RequestParam String prenom,
                           @RequestParam(required = false) String telephone, @RequestParam String role,
                           @RequestParam(required = false) Long agenceId, RedirectAttributes flash) {
        api.put("/api/users/" + id, GestionController.corpsComplet("nom", nom, "prenom", prenom,
                "telephone", telephone, "role", role, "agenceId", agenceId));
        libelles.invalider();
        flash.addFlashAttribute("ok", "Compte modifié. Le nouveau rôle s'applique à la prochaine connexion de l'utilisateur.");
        return "redirect:/admin/utilisateurs/" + id;
    }

    @PostMapping("/utilisateurs/{id}/statut")
    public String statut(@PathVariable Long id, @RequestParam boolean actif,
                         @RequestParam(required = false) String retour, RedirectAttributes flash) {
        api.patch("/api/users/" + id + "/statut", "actif", actif);
        libelles.invalider();
        flash.addFlashAttribute("ok", actif ? "Compte activé." : "Compte désactivé.");
        return Redir.vers(retour, "/admin/utilisateurs");
    }
}
