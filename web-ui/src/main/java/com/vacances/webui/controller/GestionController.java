package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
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

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Espace de gestion : tableau de bord, agences, propriétaires, équipements. */
@Controller
@RequestMapping("/gestion")
public class GestionController {

    private static final int PAR_PAGE = 8;

    private final ApiClient api;
    private final Libelles libelles;

    public GestionController(ApiClient api, Libelles libelles) {
        this.api = api;
        this.libelles = libelles;
    }

    static Map<String, Object> corps(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof String s) {
                v = s.isBlank() ? null : s.trim();
            }
            if (v != null) {
                m.put((String) kv[i], v);
            }
        }
        return m;
    }

    /** Pour une modification : les champs vides sont envoyés à null (et non ignorés). */
    static Map<String, Object> corpsComplet(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof String s) {
                v = s.isBlank() ? null : s.trim();
            }
            m.put((String) kv[i], v);
        }
        return m;
    }

    static Map<String, Object> filtre(Object... kv) {
        Map<String, Object> f = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            f.put((String) kv[i], kv[i + 1]);
        }
        return f;
    }

    private static long num(Object o) {
        return o instanceof Number n ? n.longValue() : 0;
    }

    // ---------- Tableau de bord
    @GetMapping
    public String tableau(Model model) {
        List<Map<String, Object>> reservations = api.liste("/api/reservations");
        List<Map<String, Object>> sejours = api.liste("/api/sejours");
        model.addAttribute("nbAgences", api.liste("/api/agences").size());
        model.addAttribute("nbLogements", api.liste("/api/logements").size());
        model.addAttribute("nbAnnonces", api.liste("/api/annonces").size());
        model.addAttribute("nbReservations", reservations.size());
        model.addAttribute("nbEnAttente", reservations.stream().filter(r -> "EN_ATTENTE".equals(r.get("statut"))).count());
        model.addAttribute("nbConfirmees", reservations.stream().filter(r -> "CONFIRMEE".equals(r.get("statut"))).count());
        model.addAttribute("nbEnCours", sejours.stream().filter(s -> "EN_COURS".equals(s.get("statut"))).count());
        model.addAttribute("nbAVenir", sejours.stream().filter(s -> "A_VENIR".equals(s.get("statut"))).count());
        List<Map<String, Object>> recentes = reservations.stream()
                .sorted(Comparator.comparingLong((Map<String, Object> r) -> num(r.get("id"))).reversed())
                .limit(5).toList();
        model.addAttribute("recentes", recentes);
        model.addAttribute("titres", libelles.titresAnnonces(Libelles.ids(recentes, "annonceId")));
        model.addAttribute("clients", libelles.nomsClients(Libelles.ids(recentes, "clientId")));
        return "gestion/tableau";
    }

    // ---------- Agences
    @GetMapping("/agences")
    public String agences(@RequestParam(required = false) String q, @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = api.liste("/api/agences").stream()
                .filter(a -> Texte.contient(q, a.get("nom"), a.get("ville"), a.get("email"), a.get("telephone"))).toList();
        model.addAttribute("p", Pages.paginer(liste, page, PAR_PAGE, "/gestion/agences", filtre("q", q)));
        model.addAttribute("f", filtre("q", q));
        return "gestion/agences";
    }

    @PostMapping("/agences")
    public String creerAgence(@RequestParam String nom, @RequestParam String ville,
                              @RequestParam(required = false) String telephone,
                              @RequestParam(required = false) String email, RedirectAttributes flash) {
        api.post("/api/agences", corps("nom", nom, "ville", ville, "telephone", telephone, "email", email));
        flash.addFlashAttribute("ok", "Agence créée.");
        return "redirect:/gestion/agences";
    }

    @GetMapping("/agences/{id}")
    public String detailAgence(@PathVariable Long id, Model model) {
        model.addAttribute("agence", api.objet("/api/agences/" + id));
        model.addAttribute("logements", api.liste("/api/logements", "agenceId", id));
        return "gestion/agence-detail";
    }

    @GetMapping("/agences/{id}/modifier")
    public String formAgence(@PathVariable Long id, Model model) {
        model.addAttribute("agence", api.objet("/api/agences/" + id));
        return "gestion/agence-form";
    }

    @PostMapping("/agences/{id}/modifier")
    public String modifierAgence(@PathVariable Long id, @RequestParam String nom, @RequestParam String ville,
                                 @RequestParam(required = false) String telephone,
                                 @RequestParam(required = false) String email, RedirectAttributes flash) {
        api.put("/api/agences/" + id, corpsComplet("nom", nom, "ville", ville, "telephone", telephone, "email", email));
        flash.addFlashAttribute("ok", "Agence modifiée.");
        return "redirect:/gestion/agences/" + id;
    }

    @PostMapping("/agences/{id}/supprimer")
    public String supprimerAgence(@PathVariable Long id, RedirectAttributes flash) {
        api.supprimer("/api/agences/" + id);
        flash.addFlashAttribute("ok", "Agence supprimée.");
        return "redirect:/gestion/agences";
    }

    // ---------- Propriétaires
    @GetMapping("/proprietaires")
    public String proprietaires(@RequestParam(required = false) String q, @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = api.liste("/api/proprietaires").stream()
                .filter(p -> Texte.contient(q, p.get("nom"), p.get("prenom"), p.get("email"), p.get("telephone"))).toList();
        model.addAttribute("p", Pages.paginer(liste, page, PAR_PAGE, "/gestion/proprietaires", filtre("q", q)));
        model.addAttribute("f", filtre("q", q));
        return "gestion/proprietaires";
    }

    @PostMapping("/proprietaires")
    public String creerProprietaire(@RequestParam String nom, @RequestParam String prenom, @RequestParam String email,
                                    @RequestParam(required = false) String telephone,
                                    @RequestParam(required = false) String adresse,
                                    @RequestParam(required = false) Long utilisateurId, RedirectAttributes flash) {
        api.post("/api/proprietaires", corps("nom", nom, "prenom", prenom, "email", email,
                "telephone", telephone, "adresse", adresse, "utilisateurId", utilisateurId));
        flash.addFlashAttribute("ok", "Propriétaire créé.");
        return "redirect:/gestion/proprietaires";
    }

    @GetMapping("/proprietaires/{id}")
    public String detailProprietaire(@PathVariable Long id, Model model) {
        model.addAttribute("proprietaire", api.objet("/api/proprietaires/" + id));
        model.addAttribute("logements", api.liste("/api/logements", "proprietaireId", id));
        return "gestion/proprietaire-detail";
    }

    @GetMapping("/proprietaires/{id}/modifier")
    public String formProprietaire(@PathVariable Long id, Model model) {
        model.addAttribute("proprietaire", api.objet("/api/proprietaires/" + id));
        return "gestion/proprietaire-form";
    }

    @PostMapping("/proprietaires/{id}/modifier")
    public String modifierProprietaire(@PathVariable Long id, @RequestParam String nom, @RequestParam String prenom,
                                       @RequestParam String email, @RequestParam(required = false) String telephone,
                                       @RequestParam(required = false) String adresse,
                                       @RequestParam(required = false) Long utilisateurId, RedirectAttributes flash) {
        api.put("/api/proprietaires/" + id, corpsComplet("nom", nom, "prenom", prenom, "email", email,
                "telephone", telephone, "adresse", adresse, "utilisateurId", utilisateurId));
        flash.addFlashAttribute("ok", "Propriétaire modifié.");
        return "redirect:/gestion/proprietaires/" + id;
    }

    @PostMapping("/proprietaires/{id}/supprimer")
    public String supprimerProprietaire(@PathVariable Long id, RedirectAttributes flash) {
        api.supprimer("/api/proprietaires/" + id);
        flash.addFlashAttribute("ok", "Propriétaire supprimé.");
        return "redirect:/gestion/proprietaires";
    }

    // ---------- Équipements
    @GetMapping("/equipements")
    public String equipements(@RequestParam(required = false) String q, @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = api.liste("/api/equipements").stream()
                .filter(e -> Texte.contient(q, e.get("nom"))).toList();
        model.addAttribute("p", Pages.paginer(liste, page, 12, "/gestion/equipements", filtre("q", q)));
        model.addAttribute("f", filtre("q", q));
        return "gestion/equipements";
    }

    @PostMapping("/equipements")
    public String creerEquipement(@RequestParam String nom, RedirectAttributes flash) {
        api.post("/api/equipements", corps("nom", nom));
        flash.addFlashAttribute("ok", "Équipement ajouté.");
        return "redirect:/gestion/equipements";
    }

    @PostMapping("/equipements/{id}/modifier")
    public String modifierEquipement(@PathVariable Long id, @RequestParam String nom, RedirectAttributes flash) {
        api.put("/api/equipements/" + id, corps("nom", nom));
        libelles.invalider();
        flash.addFlashAttribute("ok", "Équipement renommé.");
        return "redirect:/gestion/equipements";
    }

    @PostMapping("/equipements/{id}/supprimer")
    public String supprimerEquipement(@PathVariable Long id, RedirectAttributes flash) {
        api.supprimer("/api/equipements/" + id);
        flash.addFlashAttribute("ok", "Équipement supprimé.");
        return "redirect:/gestion/equipements";
    }
}
