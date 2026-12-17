package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import com.vacances.webui.util.Pages;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/client")
public class ClientController {

    private static final int PAR_PAGE = 8;

    private final ApiClient api;
    private final Libelles libelles;
    private final Listes listes;

    public ClientController(ApiClient api, Libelles libelles, Listes listes) {
        this.api = api;
        this.libelles = libelles;
        this.listes = listes;
    }

    static Map<String, Object> filtres(String q, String statut, String du, String au) {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("q", q);
        f.put("statut", statut);
        f.put("du", du);
        f.put("au", au);
        return f;
    }

    // ---------- Réservations
    @PostMapping("/reserver")
    public String reserver(@RequestParam Long annonceId, @RequestParam String arrivee, @RequestParam String depart,
                           @RequestParam int voyageurs, @RequestParam String methode,
                           @RequestParam(required = false) String numeroCarte, RedirectAttributes flash) {
        Map<String, Object> corps = new HashMap<>();
        corps.put("annonceId", annonceId);
        corps.put("dateArrivee", arrivee);
        corps.put("dateDepart", depart);
        corps.put("nbVoyageurs", voyageurs);
        corps.put("methode", methode);
        if (numeroCarte != null && !numeroCarte.isBlank()) {
            corps.put("numeroCarte", numeroCarte.replaceAll("\\s", ""));
        }
        try {
            api.post("/api/reservations", corps);
            flash.addFlashAttribute("ok", "Réservation confirmée : le paiement a été accepté. Bon voyage !");
        } catch (ApiException e) {
            if (e.getStatus() == 402) {
                // La réservation existe mais n'est pas payée : le client peut réessayer depuis sa liste
                flash.addFlashAttribute("erreur", "Paiement refusé. Votre réservation est en attente : "
                        + "réessayez avec une autre carte avant son expiration.");
            } else {
                throw e;
            }
        }
        return "redirect:/client/reservations";
    }

    @GetMapping("/reservations")
    public String reservations(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                               @RequestParam(required = false) String du, @RequestParam(required = false) String au,
                               @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = listes.reservations(api.liste("/api/reservations"), q, statut, du, au, false);
        Pages.Page p = Pages.paginer(liste, page, PAR_PAGE, "/client/reservations", filtres(q, statut, du, au));
        model.addAttribute("p", p);
        model.addAttribute("f", filtres(q, statut, du, au));
        model.addAttribute("titres", libelles.titresAnnonces(Libelles.ids(p.getElements(), "annonceId")));
        model.addAttribute("statuts", List.of("EN_ATTENTE", "CONFIRMEE", "ANNULEE", "TERMINEE"));
        return "client/reservations";
    }

    @PostMapping("/reservations/{id}/payer")
    public String payer(@PathVariable Long id, @RequestParam String methode,
                        @RequestParam(required = false) String numeroCarte, RedirectAttributes flash) {
        Map<String, Object> corps = new HashMap<>();
        corps.put("methode", methode);
        if (numeroCarte != null && !numeroCarte.isBlank()) {
            corps.put("numeroCarte", numeroCarte.replaceAll("\\s", ""));
        }
        api.post("/api/reservations/" + id + "/payer", corps);
        flash.addFlashAttribute("ok", "Paiement accepté : réservation confirmée.");
        return "redirect:/reservations/" + id;
    }

    @PostMapping("/reservations/{id}/annuler")
    public String annuler(@PathVariable Long id, RedirectAttributes flash) {
        Map<String, Object> r = api.post("/api/reservations/" + id + "/annuler", null);
        Object rembourse = r.get("montantRembourse");
        flash.addFlashAttribute("ok", "Réservation annulée."
                + (rembourse != null && Double.parseDouble(rembourse.toString()) > 0
                ? " Montant remboursé : " + rembourse + " MAD." : " Aucun remboursement (arrivée dans moins de 7 jours)."));
        return "redirect:/reservations/" + id;
    }

    // ---------- Séjours et avis
    @GetMapping("/sejours")
    public String sejours(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                          @RequestParam(required = false) String du, @RequestParam(required = false) String au,
                          @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = listes.sejours(api.liste("/api/sejours"), q, statut, du, au, false);
        Pages.Page p = Pages.paginer(liste, page, PAR_PAGE, "/client/sejours", filtres(q, statut, du, au));
        model.addAttribute("p", p);
        model.addAttribute("f", filtres(q, statut, du, au));
        model.addAttribute("noms", libelles.nomsLogements(Libelles.ids(p.getElements(), "logementId")));
        model.addAttribute("photos", libelles.photosLogements(Libelles.ids(p.getElements(), "logementId")));
        model.addAttribute("statuts", List.of("A_VENIR", "EN_COURS", "TERMINE"));
        return "client/sejours";
    }

    @PostMapping("/avis")
    public String avis(@RequestParam Long sejourId, @RequestParam int note,
                       @RequestParam(required = false) String commentaire, RedirectAttributes flash) {
        Map<String, Object> corps = new HashMap<>();
        corps.put("sejourId", sejourId);
        corps.put("note", note);
        if (commentaire != null && !commentaire.isBlank()) {
            corps.put("commentaire", commentaire.trim());
        }
        api.post("/api/avis", corps);
        flash.addFlashAttribute("ok", "Merci, votre avis a été publié.");
        return "redirect:/sejours/" + sejourId;
    }

    // ---------- Notifications
    @GetMapping("/notifications")
    public String notifications(@RequestParam(required = false) String etat,
                                @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = api.liste("/api/notifications").stream()
                .filter(n -> !"non-lues".equals(etat) || Boolean.FALSE.equals(n.get("lue")))
                .toList();
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("etat", etat);
        model.addAttribute("p", Pages.paginer(liste, page, 10, "/client/notifications", f));
        model.addAttribute("f", f);
        return "client/notifications";
    }

    @PostMapping("/notifications/{id}/lue")
    public String lue(@PathVariable Long id) {
        api.patch("/api/notifications/" + id + "/lue");
        return "redirect:/client/notifications";
    }

    @PostMapping("/notifications/lues")
    public String toutesLues() {
        api.patch("/api/notifications/lues");
        return "redirect:/client/notifications";
    }
}
