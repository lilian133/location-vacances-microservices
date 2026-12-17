package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import com.vacances.webui.util.Pages;
import com.vacances.webui.util.Texte;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Clients vus par le personnel. Un client n'a qu'un seul compte pour tout le réseau ; un agent ne voit que
 * les clients qui ont réservé un logement de son agence, l'administrateur les voit tous.
 */
@Controller
@RequestMapping("/gestion/clients")
public class ClientsGestionController {

    private static final int PAR_PAGE = 8;

    private final ApiClient api;
    private final Libelles libelles;
    private final Portee portee;

    public ClientsGestionController(ApiClient api, Libelles libelles, Portee portee) {
        this.api = api;
        this.libelles = libelles;
        this.portee = portee;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) String q, @RequestParam(defaultValue = "1") int page, Model model) {
        // clientId -> [nombre de réservations, dernière date d'arrivée]
        Map<String, long[]> nombres = new TreeMap<>();
        Map<String, String> derniere = new LinkedHashMap<>();
        for (Map<String, Object> r : portee.reservations()) {
            String id = String.valueOf(r.get("clientId"));
            nombres.computeIfAbsent(id, k -> new long[1])[0]++;
            String d = String.valueOf(r.get("dateArrivee"));
            if (!derniere.containsKey(id) || d.compareTo(derniere.get(id)) > 0) {
                derniere.put(id, d);
            }
        }
        List<Map<String, Object>> lignes = new ArrayList<>();
        for (Map.Entry<String, long[]> e : nombres.entrySet()) {
            Map<String, Object> u = libelles.utilisateur(e.getKey());
            Map<String, Object> ligne = new LinkedHashMap<>();
            ligne.put("id", e.getKey());
            ligne.put("nom", u == null ? "Client n° " + e.getKey() : u.get("nom"));
            ligne.put("prenom", u == null ? "" : u.get("prenom"));
            ligne.put("email", u == null ? null : u.get("email"));
            ligne.put("telephone", u == null ? null : u.get("telephone"));
            ligne.put("nbReservations", e.getValue()[0]);
            ligne.put("derniere", derniere.get(e.getKey()));
            if (Texte.contient(q, ligne.get("nom"), ligne.get("prenom"), ligne.get("email"), ligne.get("telephone"), ligne.get("id"))) {
                lignes.add(ligne);
            }
        }
        lignes.sort(Comparator.comparing((Map<String, Object> l) -> String.valueOf(l.get("nom")).toLowerCase())
                .thenComparing(l -> String.valueOf(l.get("prenom")).toLowerCase()));
        Map<String, Object> f = GestionController.filtre("q", q);
        model.addAttribute("p", Pages.paginer(lignes, page, PAR_PAGE, "/gestion/clients", f));
        model.addAttribute("f", f);
        model.addAttribute("portee", portee.limitee());
        return "gestion/clients";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Map<String, Object> client = libelles.utilisateur(id);
        if (client == null) {
            throw new ApiException(404, "Client introuvable.");
        }
        String cle = String.valueOf(id);
        List<Map<String, Object>> reservations = portee.reservations().stream()
                .filter(r -> cle.equals(String.valueOf(r.get("clientId")))).toList();
        List<Map<String, Object>> sejours = portee.sejours().stream()
                .filter(s -> cle.equals(String.valueOf(s.get("clientId")))).toList();
        model.addAttribute("client", client);
        model.addAttribute("reservations", reservations);
        model.addAttribute("sejours", sejours);
        model.addAttribute("titres", libelles.titresAnnonces(Libelles.ids(reservations, "annonceId")));
        model.addAttribute("noms", libelles.nomsLogements(Libelles.ids(sejours, "logementId")));
        model.addAttribute("portee", portee.limitee());
        return "gestion/client-detail";
    }
}
