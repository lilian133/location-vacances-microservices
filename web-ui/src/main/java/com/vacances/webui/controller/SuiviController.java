package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.util.Pages;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/** Suivi des réservations et des séjours par le personnel (agent et administrateur). */
@Controller
@RequestMapping("/gestion")
public class SuiviController {

    private static final int PAR_PAGE = 8;

    private final ApiClient api;
    private final Libelles libelles;
    private final Listes listes;
    private final Portee portee;

    public SuiviController(ApiClient api, Libelles libelles, Listes listes, Portee portee) {
        this.api = api;
        this.libelles = libelles;
        this.listes = listes;
        this.portee = portee;
    }

    @GetMapping("/reservations")
    public String reservations(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                               @RequestParam(required = false) String du, @RequestParam(required = false) String au,
                               @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = listes.reservations(portee.reservations(), q, statut, du, au, true);
        Pages.Page p = Pages.paginer(liste, page, PAR_PAGE, "/gestion/reservations", ClientController.filtres(q, statut, du, au));
        model.addAttribute("p", p);
        model.addAttribute("f", ClientController.filtres(q, statut, du, au));
        model.addAttribute("titres", libelles.titresAnnonces(Libelles.ids(p.getElements(), "annonceId")));
        model.addAttribute("clients", libelles.nomsClients(Libelles.ids(p.getElements(), "clientId")));
        model.addAttribute("statuts", List.of("EN_ATTENTE", "CONFIRMEE", "ANNULEE", "TERMINEE"));
        return "gestion/reservations";
    }

    @PostMapping("/reservations/{id}/annuler")
    public String annuler(@PathVariable Long id, @RequestParam(required = false) String retour, RedirectAttributes flash) {
        api.post("/api/reservations/" + id + "/annuler", null);
        flash.addFlashAttribute("ok", "Réservation annulée.");
        return Redir.vers(retour, "/gestion/reservations");
    }

    @GetMapping("/sejours")
    public String sejours(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                          @RequestParam(required = false) String du, @RequestParam(required = false) String au,
                          @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = listes.sejours(portee.sejours(), q, statut, du, au, true);
        Pages.Page p = Pages.paginer(liste, page, PAR_PAGE, "/gestion/sejours", ClientController.filtres(q, statut, du, au));
        model.addAttribute("p", p);
        model.addAttribute("f", ClientController.filtres(q, statut, du, au));
        model.addAttribute("noms", libelles.nomsLogements(Libelles.ids(p.getElements(), "logementId")));
        model.addAttribute("clients", libelles.nomsClients(Libelles.ids(p.getElements(), "clientId")));
        model.addAttribute("statuts", List.of("A_VENIR", "EN_COURS", "TERMINE"));
        return "gestion/sejours";
    }

    @PostMapping("/sejours/{id}/{action:check-in|check-out}")
    public String checkInOut(@PathVariable Long id, @PathVariable String action,
                             @RequestParam(required = false) String retour, RedirectAttributes flash) {
        api.post("/api/sejours/" + id + "/" + action, null);
        flash.addFlashAttribute("ok", "check-in".equals(action) ? "Arrivée enregistrée." : "Départ enregistré : séjour terminé.");
        return Redir.vers(retour, "/gestion/sejours");
    }
}
