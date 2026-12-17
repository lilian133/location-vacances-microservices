package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import com.vacances.webui.security.SessionUser;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

/**
 * Pages « Détails » d'une réservation et d'un séjour, communes à tous les rôles connectés.
 * Les droits sont vérifiés par les services (un client ne peut ouvrir que les siennes) ;
 * l'identité du client n'est affichée qu'au personnel.
 */
@Controller
public class DetailController {

    private final ApiClient api;
    private final Libelles libelles;

    public DetailController(ApiClient api, Libelles libelles) {
        this.api = api;
        this.libelles = libelles;
    }

    private static String retour(SessionUser u, String suffixe) {
        return switch (u.getRole()) {
            case "CLIENT" -> "/client/" + suffixe;
            case "PROPRIETAIRE" -> "/proprio/" + suffixe;
            default -> "/gestion/" + suffixe;
        };
    }

    @GetMapping("/reservations/{id}")
    public String reservation(@PathVariable Long id, HttpSession session, Model model) {
        SessionUser u = (SessionUser) session.getAttribute("user");
        Map<String, Object> r = api.objet("/api/reservations/" + id);
        model.addAttribute("r", r);
        model.addAttribute("annonce", libelles.annonce(r.get("annonceId")));
        model.addAttribute("logement", libelles.logement(r.get("logementId")));
        try {
            model.addAttribute("paiements", api.liste("/api/paiements/reservation/" + id));
        } catch (ApiException e) {
            model.addAttribute("paiements", List.of()); // le propriétaire n'a pas accès aux paiements
        }
        Map<String, Object> sejour = api.liste("/api/sejours").stream()
                .filter(s -> String.valueOf(s.get("reservationId")).equals(String.valueOf(id)))
                .findFirst().orElse(null);
        model.addAttribute("sejour", sejour);
        model.addAttribute("client", u.isStaff() ? libelles.utilisateur(r.get("clientId")) : null);
        model.addAttribute("retour", retour(u, "reservations"));
        return "detail/reservation";
    }

    @GetMapping("/sejours/{id}")
    public String sejour(@PathVariable Long id, HttpSession session, Model model) {
        SessionUser u = (SessionUser) session.getAttribute("user");
        Map<String, Object> s = api.objet("/api/sejours/" + id);
        model.addAttribute("s", s);
        model.addAttribute("logement", libelles.logement(s.get("logementId")));
        try {
            model.addAttribute("r", api.objet("/api/reservations/" + s.get("reservationId")));
        } catch (ApiException e) {
            model.addAttribute("r", null);
        }
        model.addAttribute("client", u.isStaff() ? libelles.utilisateur(s.get("clientId")) : null);
        model.addAttribute("retour", retour(u, "sejours"));
        return "detail/sejour";
    }
}
