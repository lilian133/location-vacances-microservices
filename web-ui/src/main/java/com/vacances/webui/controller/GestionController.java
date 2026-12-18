package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.util.Pages;
import com.vacances.webui.util.Texte;
import com.vacances.webui.security.SessionUser;
import jakarta.servlet.http.HttpSession;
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
    private final Portee portee;

    public GestionController(ApiClient api, Libelles libelles, Portee portee) {
        this.api = api;
        this.libelles = libelles;
        this.portee = portee;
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
        List<Map<String, Object>> reservations = portee.reservations();
        List<Map<String, Object>> sejours = portee.sejours();
        model.addAttribute("nbAgences", portee.limitee() ? (portee.agenceId() == null ? 0 : 1) : api.liste("/api/agences").size());
        model.addAttribute("nbLogements", portee.logements().size());
        List<Map<String, Object>> annoncesVisibles = portee.annonces();
        model.addAttribute("nbAnnonces", annoncesVisibles.size());
        model.addAttribute("nbBrouillons", annoncesVisibles.stream().filter(a -> "BROUILLON".equals(a.get("statut"))).count());
        model.addAttribute("nbClients", reservations.stream().map(r -> r.get("clientId")).distinct().count());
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
                .filter(a -> !portee.limitee() || String.valueOf(a.get("id")).equals(String.valueOf(portee.agenceId())))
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
        Pages.Page pg = Pages.paginer(liste, page, PAR_PAGE, "/gestion/proprietaires", filtre("q", q));
        model.addAttribute("p", pg);
        model.addAttribute("f", filtre("q", q));
        model.addAttribute("comptesValides", comptesValides(pg.getElements()));
        model.addAttribute("comptesLibres", comptesLibres(null));
        return "gestion/proprietaires";
    }

    /** Identifiants (texte) des comptes rattachés qui existent réellement ; un lien vers un compte absent est signalé. */
    private java.util.Set<String> comptesValides(List<Map<String, Object>> proprietaires) {
        java.util.Set<String> valides = new java.util.HashSet<>();
        for (Map<String, Object> pr : proprietaires) {
            Object uid = pr.get("utilisateurId");
            if (uid != null && libelles.utilisateur(uid) != null) {
                valides.add(String.valueOf(uid));
            }
        }
        return valides;
    }

    /**
     * Comptes au rôle PROPRIETAIRE encore sans fiche (liste réservée à l'administrateur, seul à pouvoir lire les comptes).
     * Le compte déjà rattaché à la fiche modifiée reste proposé.
     */
    private List<Map<String, Object>> comptesLibres(Object ficheCourante) {
        if (portee.limitee()) {
            return List.of();
        }
        java.util.Set<String> pris = new java.util.HashSet<>();
        for (Map<String, Object> pr : api.liste("/api/proprietaires")) {
            if (pr.get("utilisateurId") != null && !String.valueOf(pr.get("id")).equals(String.valueOf(ficheCourante))) {
                pris.add(String.valueOf(pr.get("utilisateurId")));
            }
        }
        return api.liste("/api/users").stream()
                .filter(c -> "PROPRIETAIRE".equals(c.get("role")) && !pris.contains(String.valueOf(c.get("id"))))
                .toList();
    }

    /**
     * Création d'un propriétaire : si l'e-mail existe déjà, on renvoie vers la fiche existante (pas de doublon).
     * Case « créer un compte » : le compte de connexion est créé d'abord, puis la fiche lui est rattachée.
     */
    @PostMapping("/proprietaires")
    public String creerProprietaire(@RequestParam String nom, @RequestParam String prenom, @RequestParam String email,
                                    @RequestParam(required = false) String telephone,
                                    @RequestParam(required = false) String adresse,
                                    @RequestParam(required = false) Long utilisateurId,
                                    @RequestParam(defaultValue = "false") boolean creerCompte,
                                    @RequestParam(required = false) String motDePasse,
                                    HttpSession session, RedirectAttributes flash) {
        String mail = email.trim();
        Map<String, Object> existant = api.liste("/api/proprietaires").stream()
                .filter(p -> mail.equalsIgnoreCase(String.valueOf(p.get("email")))).findFirst().orElse(null);
        if (existant != null) {
            flash.addFlashAttribute("ok", "Ce propriétaire existe déjà : sa fiche est affichée, vous pouvez lui rattacher vos logements.");
            return "redirect:/gestion/proprietaires/" + existant.get("id");
        }
        SessionUser u = (SessionUser) session.getAttribute("user");
        Object compte = "ADMIN".equals(u.role()) ? utilisateurId : null; // admin : compte choisi dans la liste
        if (creerCompte) {
            if (motDePasse == null || motDePasse.length() < 8) {
                flash.addFlashAttribute("erreur", "Le mot de passe provisoire doit contenir au moins 8 caractères.");
                return "redirect:/gestion/proprietaires";
            }
            Map<String, Object> c = api.post("/api/users/proprietaire", corps("nom", nom, "prenom", prenom,
                    "email", mail, "motDePasse", motDePasse, "telephone", telephone));
            compte = c.get("id");
        }
        api.post("/api/proprietaires", corps("nom", nom, "prenom", prenom, "email", mail,
                "telephone", telephone, "adresse", adresse, "utilisateurId", compte));
        flash.addFlashAttribute("ok", creerCompte
                ? "Propriétaire créé avec son compte de connexion. Transmettez-lui son e-mail et le mot de passe provisoire : il le changera depuis « Mon profil »."
                : "Propriétaire créé.");
        return "redirect:/gestion/proprietaires";
    }

    /** Crée le compte de connexion d'un propriétaire qui n'en a pas encore et le rattache à sa fiche. */
    @PostMapping("/proprietaires/{id}/compte")
    public String creerCompteProprietaire(@PathVariable Long id, @RequestParam String motDePasse, RedirectAttributes flash) {
        Map<String, Object> p = api.objet("/api/proprietaires/" + id);
        if (p.get("utilisateurId") != null && libelles.utilisateur(p.get("utilisateurId")) != null) {
            flash.addFlashAttribute("erreur", "Ce propriétaire a déjà un compte.");
            return "redirect:/gestion/proprietaires/" + id;
        }
        if (motDePasse.length() < 8) {
            flash.addFlashAttribute("erreur", "Le mot de passe provisoire doit contenir au moins 8 caractères.");
            return "redirect:/gestion/proprietaires/" + id;
        }
        Map<String, Object> c = api.post("/api/users/proprietaire", corps("nom", p.get("nom"), "prenom", p.get("prenom"),
                "email", p.get("email"), "motDePasse", motDePasse, "telephone", p.get("telephone")));
        api.put("/api/proprietaires/" + id, corpsComplet("nom", p.get("nom"), "prenom", p.get("prenom"), "email", p.get("email"),
                "telephone", p.get("telephone"), "adresse", p.get("adresse"), "utilisateurId", c.get("id")));
        flash.addFlashAttribute("ok", "Compte créé et rattaché. Transmettez-lui l'e-mail et le mot de passe provisoire.");
        return "redirect:/gestion/proprietaires/" + id;
    }

    @GetMapping("/proprietaires/{id}")
    @SuppressWarnings("unchecked")
    public String detailProprietaire(@PathVariable Long id, Model model) {
        model.addAttribute("proprietaire", api.objet("/api/proprietaires/" + id));
        List<Map<String, Object>> tous = api.liste("/api/logements", "proprietaireId", id);
        model.addAttribute("logements", portee.reduire(tous, "id"));
        model.addAttribute("autresLogements", tous.size() - portee.reduire(tous, "id").size());
        model.addAttribute("modifiable", portee.proprietaireModifiable(id));
        Map<String, Object> fiche = (Map<String, Object>) model.getAttribute("proprietaire");
        model.addAttribute("compte", fiche.get("utilisateurId") == null ? null : libelles.utilisateur(fiche.get("utilisateurId")));
        return "gestion/proprietaire-detail";
    }

    @GetMapping("/proprietaires/{id}/modifier")
    public String formProprietaire(@PathVariable Long id, Model model) {
        model.addAttribute("proprietaire", api.objet("/api/proprietaires/" + id));
        model.addAttribute("comptesLibres", comptesLibres(id));
        return "gestion/proprietaire-form";
    }

    @PostMapping("/proprietaires/{id}/modifier")
    public String modifierProprietaire(@PathVariable Long id, @RequestParam String nom, @RequestParam String prenom,
                                       @RequestParam String email, @RequestParam(required = false) String telephone,
                                       @RequestParam(required = false) String adresse,
                                       @RequestParam(required = false) Long utilisateurId,
                                       HttpSession session, RedirectAttributes flash) {
        SessionUser u = (SessionUser) session.getAttribute("user");
        // Seul l'administrateur change le compte rattaché ; pour un agent on conserve le lien existant
        Object compte = "ADMIN".equals(u.role()) ? utilisateurId : api.objet("/api/proprietaires/" + id).get("utilisateurId");
        api.put("/api/proprietaires/" + id, corpsComplet("nom", nom, "prenom", prenom, "email", email,
                "telephone", telephone, "adresse", adresse, "utilisateurId", compte));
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
