package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import com.vacances.webui.security.SessionUser;
import com.vacances.webui.util.Pages;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Espace du propriétaire : lecture seule de ses logements, réservations, séjours et avis (règle RG8). */
@Controller
@RequestMapping("/proprio")
public class ProprioController {

    private static final int PAR_PAGE = 8;

    private final ApiClient api;
    private final Libelles libelles;
    private final Listes listes;

    public ProprioController(ApiClient api, Libelles libelles, Listes listes) {
        this.api = api;
        this.libelles = libelles;
        this.listes = listes;
    }

    private List<Map<String, Object>> mesLogements(HttpSession session, Model model) {
        SessionUser u = (SessionUser) session.getAttribute("user");
        try {
            Map<String, Object> profil = api.objet("/api/proprietaires/par-utilisateur/" + u.getId());
            model.addAttribute("profil", profil);
            return api.liste("/api/logements", "proprietaireId", profil.get("id"));
        } catch (ApiException e) {
            if (e.getStatus() == 404) {
                model.addAttribute("sansProfil", true);
                return List.of();
            }
            throw e;
        }
    }

    @GetMapping
    public String tableau(HttpSession session, Model model) {
        List<Map<String, Object>> logements = mesLogements(session, model);
        model.addAttribute("logements", logements);
        if (!logements.isEmpty()) {
            List<Map<String, Object>> reservations = api.liste("/api/reservations");
            List<Map<String, Object>> sejours = api.liste("/api/sejours");
            model.addAttribute("nbReservations", reservations.size());
            model.addAttribute("nbConfirmees", reservations.stream().filter(r -> "CONFIRMEE".equals(r.get("statut"))).count());
            model.addAttribute("nbSejoursEnCours", sejours.stream().filter(s -> "EN_COURS".equals(s.get("statut"))).count());
            model.addAttribute("nbSejoursAVenir", sejours.stream().filter(s -> "A_VENIR".equals(s.get("statut"))).count());
            double revenus = reservations.stream().filter(r -> "CONFIRMEE".equals(r.get("statut")) || "TERMINEE".equals(r.get("statut")))
                    .mapToDouble(r -> ((Number) r.get("prixTotal")).doubleValue()).sum();
            model.addAttribute("revenus", revenus);
            model.addAttribute("photos", libelles.photosLogements(Libelles.ids(logements, "id")));
        }
        return "proprio/tableau";
    }

    @GetMapping("/reservations")
    public String reservations(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                               @RequestParam(required = false) String du, @RequestParam(required = false) String au,
                               @RequestParam(defaultValue = "1") int page, HttpSession session, Model model) {
        List<Map<String, Object>> logements = mesLogements(session, model);
        List<Map<String, Object>> tout = logements.isEmpty() ? List.of() : api.liste("/api/reservations");
        List<Map<String, Object>> liste = listes.reservations(tout, q, statut, du, au, false);
        Pages.Page p = Pages.paginer(liste, page, PAR_PAGE, "/proprio/reservations", ClientController.filtres(q, statut, du, au));
        model.addAttribute("p", p);
        model.addAttribute("f", ClientController.filtres(q, statut, du, au));
        model.addAttribute("noms", libelles.nomsLogements(Libelles.ids(p.getElements(), "logementId")));
        model.addAttribute("statuts", List.of("EN_ATTENTE", "CONFIRMEE", "ANNULEE", "TERMINEE"));
        return "proprio/reservations";
    }

    @GetMapping("/sejours")
    public String sejours(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                          @RequestParam(required = false) String du, @RequestParam(required = false) String au,
                          @RequestParam(defaultValue = "1") int page, HttpSession session, Model model) {
        List<Map<String, Object>> logements = mesLogements(session, model);
        List<Map<String, Object>> tout = logements.isEmpty() ? List.of() : api.liste("/api/sejours");
        List<Map<String, Object>> liste = listes.sejours(tout, q, statut, du, au, false);
        Pages.Page p = Pages.paginer(liste, page, PAR_PAGE, "/proprio/sejours", ClientController.filtres(q, statut, du, au));
        model.addAttribute("p", p);
        model.addAttribute("f", ClientController.filtres(q, statut, du, au));
        model.addAttribute("noms", libelles.nomsLogements(Libelles.ids(p.getElements(), "logementId")));
        model.addAttribute("statuts", List.of("A_VENIR", "EN_COURS", "TERMINE"));
        return "proprio/sejours";
    }

    @GetMapping("/avis")
    public String avis(HttpSession session, Model model) {
        List<Map<String, Object>> logements = mesLogements(session, model);
        List<Map<String, Object>> blocs = new ArrayList<>();
        for (Map<String, Object> l : logements) {
            blocs.add(Map.of(
                    "logement", l,
                    "avis", api.liste("/api/avis", "logementId", l.get("id")),
                    "resume", api.objet("/api/avis/logement/" + l.get("id") + "/resume")));
        }
        model.addAttribute("blocs", blocs);
        return "proprio/avis";
    }
}
