package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import com.vacances.webui.security.SessionUser;
import com.vacances.webui.util.Pages;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PublicController {

    private static final int PAR_PAGE = 9;

    private final ApiClient api;
    private final Libelles libelles;

    public PublicController(ApiClient api, Libelles libelles) {
        this.api = api;
        this.libelles = libelles;
    }

    @GetMapping("/")
    public String accueil(@RequestParam(required = false) String ville,
                          @RequestParam(required = false) String voyageurs,
                          @RequestParam(required = false) String prixMax,
                          @RequestParam(required = false) String arrivee,
                          @RequestParam(required = false) String depart,
                          @RequestParam(required = false) String tri,
                          @RequestParam(required = false) List<String> equipements,
                          @RequestParam(defaultValue = "1") int page,
                          Model model) {
        List<String> eq = equipements == null || equipements.isEmpty() ? null : equipements;
        List<Map<String, Object>> annonces = new java.util.ArrayList<>(api.liste("/api/annonces",
                "ville", ville, "voyageurs", voyageurs, "prixMax", prixMax,
                "arrivee", arrivee, "depart", depart, "equipements", eq));
        if ("prix_asc".equals(tri)) {
            annonces.sort(Comparator.comparingDouble(a -> ((Number) a.get("prixParNuit")).doubleValue()));
        } else if ("prix_desc".equals(tri)) {
            annonces.sort(Comparator.comparingDouble((Map<String, Object> a) -> ((Number) a.get("prixParNuit")).doubleValue()).reversed());
        }

        // Toutes les clés doivent exister (même à null) : SpEL refuse ${f.ville} si la clé est absente de la Map
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("ville", ville);
        f.put("voyageurs", voyageurs);
        f.put("prixMax", prixMax);
        f.put("arrivee", arrivee);
        f.put("depart", depart);
        f.put("tri", tri);
        Map<String, Object> filtres = new LinkedHashMap<>(f);
        filtres.put("equipements", eq);

        Pages.Page p = Pages.paginer(annonces, page, PAR_PAGE, "/", filtres);
        model.addAttribute("p", p);
        model.addAttribute("photos", libelles.photosLogements(Libelles.ids(p.getElements(), "logementId")));
        model.addAttribute("equipementsDispo", api.liste("/api/equipements"));
        model.addAttribute("f", f);
        model.addAttribute("equipementsChoisis", eq == null ? List.of() : eq);
        return "accueil";
    }

    @GetMapping("/annonces/{id}")
    public String detail(@PathVariable Long id,
                         @RequestParam(required = false) String arrivee,
                         @RequestParam(required = false) String depart,
                         @RequestParam(required = false) String voyageurs,
                         jakarta.servlet.http.HttpSession session,
                         Model model) {
        Map<String, Object> annonce = api.objet("/api/annonces/" + id);
        // Un brouillon ou une annonce retirée n'est visible que du personnel
        SessionUser courant = (SessionUser) session.getAttribute("user");
        if (!"PUBLIEE".equals(annonce.get("statut")) && (courant == null || !courant.isStaff())) {
            throw new ApiException(404, "Cette annonce n'est pas (ou plus) publiée.");
        }
        model.addAttribute("annonce", annonce);
        Object logementId = annonce.get("logementId");
        model.addAttribute("logement", libelles.logement(logementId));
        model.addAttribute("avis", api.liste("/api/avis", "logementId", logementId));
        model.addAttribute("resume", api.objet("/api/avis/logement/" + logementId + "/resume"));
        // Périodes ouvertes à la location : on les montre pour que le client choisisse des dates valides
        List<Map<String, Object>> ouvertes = api.liste("/api/annonces/" + id + "/periodes").stream()
                .filter(p -> "DISPONIBLE".equals(p.get("statut")))
                .toList();
        model.addAttribute("periodesOuvertes", ouvertes);
        model.addAttribute("arrivee", arrivee);
        model.addAttribute("depart", depart);
        model.addAttribute("voyageurs", voyageurs == null || voyageurs.isBlank() ? "1" : voyageurs);
        if (arrivee != null && !arrivee.isBlank() && depart != null && !depart.isBlank()) {
            try {
                model.addAttribute("dispo", api.objet("/api/annonces/" + id + "/disponibilite",
                        "arrivee", arrivee, "depart", depart, "voyageurs", voyageurs));
            } catch (ApiException e) {
                model.addAttribute("erreurDispo", e.getMessage());
            }
        }
        return "annonce";
    }

    /** Fiche publique d'un logement : toutes ses informations et ses photos. */
    @GetMapping("/logements/{id}")
    public String logement(@PathVariable Long id, Model model) {
        model.addAttribute("logement", api.objet("/api/logements/" + id));
        model.addAttribute("avis", api.liste("/api/avis", "logementId", id));
        model.addAttribute("resume", api.objet("/api/avis/logement/" + id + "/resume"));
        return "logement";
    }
}
