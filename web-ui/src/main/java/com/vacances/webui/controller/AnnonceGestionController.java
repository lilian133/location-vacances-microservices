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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Annonces : publication, périodes de disponibilité et tarifs saisonniers. */
@Controller
@RequestMapping("/gestion/annonces")
public class AnnonceGestionController {

    private final ApiClient api;
    private final Libelles libelles;
    private final Portee portee;

    public AnnonceGestionController(ApiClient api, Libelles libelles, Portee portee) {
        this.api = api;
        this.libelles = libelles;
        this.portee = portee;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                        @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> recherchees = portee.annonces().stream()
                .filter(a -> Texte.contient(q, a.get("titre"), a.get("ville"), a.get("id"))).toList();
        // Compteurs des onglets (Brouillons / Publiées / Retirées), calculés avant le filtre de statut
        Map<String, Object> comptes = GestionController.filtre("TOUTES", recherchees.size(), "BROUILLON", 0L, "PUBLIEE", 0L, "RETIREE", 0L);
        for (String s : List.of("BROUILLON", "PUBLIEE", "RETIREE")) {
            comptes.put(s, recherchees.stream().filter(a -> s.equals(a.get("statut"))).count());
        }
        String st = statut == null || statut.isBlank() ? null : statut;
        List<Map<String, Object>> liste = recherchees.stream().filter(a -> st == null || st.equals(a.get("statut"))).toList();
        Map<String, Object> f = GestionController.filtre("q", q, "statut", st);
        Pages.Page p = Pages.paginer(liste, page, 8, "/gestion/annonces", f);
        model.addAttribute("p", p);
        model.addAttribute("f", f);
        model.addAttribute("comptes", comptes);
        model.addAttribute("statutsAnnonce", List.of("BROUILLON", "PUBLIEE", "RETIREE"));
        model.addAttribute("photos", libelles.photosLogements(Libelles.ids(p.getElements(), "logementId")));
        return "gestion/annonces";
    }

    @GetMapping("/ouvrir")
    public String ouvrir(@RequestParam Long id) {
        return "redirect:/gestion/annonces/" + id;
    }

    @GetMapping("/nouvelle")
    public String nouvelle(@RequestParam Long logementId, Model model) {
        portee.exigerLogement(logementId);
        model.addAttribute("logement", api.objet("/api/logements/" + logementId));
        return "gestion/annonce-nouvelle";
    }

    @PostMapping
    public String creer(@RequestParam Long logementId, @RequestParam String titre,
                        @RequestParam(required = false) String description, RedirectAttributes flash) {
        portee.exigerLogement(logementId);
        Map<String, Object> a = api.post("/api/annonces", GestionController.corps("logementId", logementId,
                "titre", titre, "description", description));
        flash.addFlashAttribute("ok", "Annonce créée en brouillon. Ouvrez des dates à la location, puis publiez-la.");
        return "redirect:/gestion/annonces/" + a.get("id");
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Map<String, Object> annonce = api.objet("/api/annonces/" + id);
        List<Map<String, Object>> periodes = api.liste("/api/annonces/" + id + "/periodes");
        model.addAttribute("annonce", annonce);
        model.addAttribute("periodes", periodes);
        model.addAttribute("tarifs", api.liste("/api/annonces/" + id + "/tarifs"));
        model.addAttribute("sansPeriodeOuverte", periodes.stream().noneMatch(p -> "DISPONIBLE".equals(p.get("statut"))));
        model.addAttribute("logement", libelles.logement(annonce.get("logementId")));
        model.addAttribute("aujourdhui", LocalDate.now().toString());
        return "gestion/annonce";
    }

    @PostMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, @RequestParam String titre,
                           @RequestParam(required = false) String description, RedirectAttributes flash) {
        api.put("/api/annonces/" + id, GestionController.corpsComplet("titre", titre, "description", description));
        libelles.invalider();
        flash.addFlashAttribute("ok", "Annonce modifiée.");
        return "redirect:/gestion/annonces/" + id;
    }

    @PostMapping("/{id}/{action:publier|retirer|synchroniser}")
    public String action(@PathVariable Long id, @PathVariable String action, RedirectAttributes flash) {
        api.post("/api/annonces/" + id + "/" + action, null);
        libelles.invalider();
        flash.addFlashAttribute("ok", switch (action) {
            case "publier" -> "Annonce publiée : elle apparaît maintenant sur le site.";
            case "retirer" -> "Annonce retirée du site.";
            default -> "Données recopiées depuis le logement.";
        });
        return "redirect:/gestion/annonces/" + id;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        api.supprimer("/api/annonces/" + id);
        libelles.invalider();
        flash.addFlashAttribute("ok", "Annonce supprimée.");
        return "redirect:/gestion/annonces";
    }

    // ---------- Périodes
    @PostMapping("/{id}/periodes")
    public String ajouterPeriode(@PathVariable Long id, @RequestParam String dateDebut, @RequestParam String dateFin,
                                 @RequestParam String statut, RedirectAttributes flash) {
        api.post("/api/annonces/" + id + "/periodes", GestionController.corps("dateDebut", dateDebut,
                "dateFin", dateFin, "statut", statut));
        flash.addFlashAttribute("ok", "Période ajoutée.");
        return "redirect:/gestion/annonces/" + id;
    }

    /** Raccourci : ouvre l'annonce à la location à partir d'aujourd'hui pour le nombre de jours choisi. */
    @PostMapping("/{id}/ouvrir-periode")
    public String ouvrirPeriode(@PathVariable Long id, @RequestParam(defaultValue = "365") int jours, RedirectAttributes flash) {
        LocalDate debut = LocalDate.now();
        api.post("/api/annonces/" + id + "/periodes", GestionController.corps("dateDebut", debut.toString(),
                "dateFin", debut.plusDays(Math.max(1, Math.min(jours, 1095))).toString(), "statut", "DISPONIBLE"));
        flash.addFlashAttribute("ok", "L'annonce est ouverte à la location pour " + jours + " jours.");
        return "redirect:/gestion/annonces/" + id;
    }

    @PostMapping("/{id}/periodes/{periodeId}/supprimer")
    public String supprimerPeriode(@PathVariable Long id, @PathVariable Long periodeId, RedirectAttributes flash) {
        api.supprimer("/api/annonces/" + id + "/periodes/" + periodeId);
        flash.addFlashAttribute("ok", "Période supprimée.");
        return "redirect:/gestion/annonces/" + id;
    }

    // ---------- Tarifs
    @PostMapping("/{id}/tarifs")
    public String ajouterTarif(@PathVariable Long id, @RequestParam String dateDebut, @RequestParam String dateFin,
                               @RequestParam BigDecimal prixParNuit, RedirectAttributes flash) {
        api.post("/api/annonces/" + id + "/tarifs", GestionController.corps("dateDebut", dateDebut,
                "dateFin", dateFin, "prixParNuit", prixParNuit));
        flash.addFlashAttribute("ok", "Tarif saisonnier ajouté.");
        return "redirect:/gestion/annonces/" + id;
    }

    @PostMapping("/{id}/tarifs/{tarifId}/supprimer")
    public String supprimerTarif(@PathVariable Long id, @PathVariable Long tarifId, RedirectAttributes flash) {
        api.supprimer("/api/annonces/" + id + "/tarifs/" + tarifId);
        flash.addFlashAttribute("ok", "Tarif supprimé.");
        return "redirect:/gestion/annonces/" + id;
    }
}
