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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** Logements : liste, fiche détaillée, modification et photos (envoi depuis l'appareil ou par lien). */
@Controller
@RequestMapping("/gestion/logements")
public class LogementGestionController {

    private static final int PAR_PAGE = 8;
    private static final long TAILLE_MAX = 5L * 1024 * 1024;
    private static final Pattern NOM_FICHIER = Pattern.compile("^[0-9a-f\\-]{36}\\.(jpg|png|webp|gif)$");
    private static final List<String> TYPES = List.of("APPARTEMENT", "VILLA", "RIAD", "STUDIO", "MAISON");

    private final ApiClient api;
    private final Libelles libelles;
    private final Path dossierPhotos;
    private final Portee portee;

    public LogementGestionController(ApiClient api, Libelles libelles, Path dossierPhotos, Portee portee) {
        this.api = api;
        this.libelles = libelles;
        this.dossierPhotos = dossierPhotos;
        this.portee = portee;
    }

    /** Un agent crée et modifie les logements pour sa propre agence, quoi que dise le formulaire. */
    private Long agencePour(Long demandee) {
        if (portee.limitee()) {
            if (portee.agenceId() == null) {
                throw new ApiException(403, "Votre compte n'est rattaché à aucune agence : contactez l'administrateur.");
            }
            return portee.agenceId();
        }
        return demandee;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) String q, @RequestParam(required = false) String type,
                        @RequestParam(required = false) String etat, @RequestParam(defaultValue = "1") int page, Model model) {
        List<Map<String, Object>> liste = portee.logements().stream()
                .filter(l -> Texte.contient(q, l.get("nom"), l.get("ville"), l.get("adresse")))
                .filter(l -> type == null || type.isBlank() || type.equals(l.get("type")))
                .filter(l -> etat == null || etat.isBlank() || ("actif".equals(etat) == Boolean.TRUE.equals(l.get("actif"))))
                .toList();
        Map<String, Object> f = GestionController.filtre("q", q, "type", type, "etat", etat);
        model.addAttribute("p", Pages.paginer(liste, page, PAR_PAGE, "/gestion/logements", f));
        model.addAttribute("f", f);
        model.addAttribute("types", TYPES);
        model.addAttribute("agences", portee.limitee() ? List.of() : api.liste("/api/agences"));
        model.addAttribute("proprietaires", api.liste("/api/proprietaires"));
        model.addAttribute("equipements", api.liste("/api/equipements"));
        return "gestion/logements";
    }

    @PostMapping
    public String creer(@RequestParam String nom, @RequestParam String adresse, @RequestParam String ville,
                        @RequestParam int capacite, @RequestParam int nombreChambres, @RequestParam BigDecimal prixParNuit,
                        @RequestParam(required = false) String description, @RequestParam String type,
                        @RequestParam(required = false) Long agenceId, @RequestParam Long proprietaireId,
                        @RequestParam(required = false) List<Long> equipementIds, RedirectAttributes flash) {
        Map<String, Object> l = api.post("/api/logements", GestionController.corps("nom", nom, "adresse", adresse,
                "ville", ville, "capacite", capacite, "nombreChambres", nombreChambres, "prixParNuit", prixParNuit,
                "description", description, "type", type, "agenceId", agencePour(agenceId), "proprietaireId", proprietaireId,
                "equipementIds", equipementIds == null ? List.of() : equipementIds));
        flash.addFlashAttribute("ok", "Logement créé. Ajoutez maintenant des photos.");
        return "redirect:/gestion/logements/" + l.get("id");
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Map<String, Object> l = api.objet("/api/logements/" + id);
        model.addAttribute("l", l);
        model.addAttribute("agence", libelleOuNull("/api/agences/" + l.get("agenceId")));
        model.addAttribute("proprietaire", libelleOuNull("/api/proprietaires/" + l.get("proprietaireId")));
        return "gestion/logement-detail";
    }

    private Map<String, Object> libelleOuNull(String chemin) {
        try {
            return api.objet(chemin);
        } catch (ApiException e) {
            return null;
        }
    }

    @GetMapping("/{id}/modifier")
    public String formulaire(@PathVariable Long id, Model model) {
        Map<String, Object> l = api.objet("/api/logements/" + id);
        model.addAttribute("l", l);
        java.util.List<String> idsEq = new java.util.ArrayList<>();
        if (l.get("equipements") instanceof java.util.List<?> eqs) {
            for (Object o : eqs) {
                if (o instanceof Map<?, ?> m) {
                    idsEq.add(String.valueOf(m.get("id")));
                }
            }
        }
        model.addAttribute("idsEq", idsEq);
        model.addAttribute("types", TYPES);
        model.addAttribute("agences", portee.limitee() ? List.of() : api.liste("/api/agences"));
        model.addAttribute("proprietaires", api.liste("/api/proprietaires"));
        model.addAttribute("equipements", api.liste("/api/equipements"));
        return "gestion/logement-form";
    }

    @PostMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, @RequestParam String nom, @RequestParam String adresse,
                           @RequestParam String ville, @RequestParam int capacite, @RequestParam int nombreChambres,
                           @RequestParam BigDecimal prixParNuit, @RequestParam(required = false) String description,
                           @RequestParam String type, @RequestParam(required = false) Long agenceId, @RequestParam Long proprietaireId,
                           @RequestParam(required = false) List<Long> equipementIds, RedirectAttributes flash) {
        api.put("/api/logements/" + id, GestionController.corpsComplet("nom", nom, "adresse", adresse, "ville", ville,
                "capacite", capacite, "nombreChambres", nombreChambres, "prixParNuit", prixParNuit,
                "description", description, "type", type, "agenceId", agencePour(agenceId), "proprietaireId", proprietaireId,
                "equipementIds", equipementIds == null ? List.of() : equipementIds));
        libelles.invalider();
        flash.addFlashAttribute("ok", "Logement modifié. Pensez à synchroniser son annonce pour recopier le prix, la capacité et les équipements.");
        return "redirect:/gestion/logements/" + id;
    }

    @PostMapping("/{id}/statut")
    public String statut(@PathVariable Long id, @RequestParam boolean actif,
                         @RequestParam(required = false) String retour, RedirectAttributes flash) {
        api.patch("/api/logements/" + id + "/statut", "actif", actif);
        libelles.invalider();
        flash.addFlashAttribute("ok", actif ? "Logement activé." : "Logement désactivé.");
        return Redir.vers(retour, "/gestion/logements/" + id);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        api.supprimer("/api/logements/" + id);
        libelles.invalider();
        flash.addFlashAttribute("ok", "Logement supprimé.");
        return "redirect:/gestion/logements";
    }

    // ---------- Photos
    @PostMapping("/{id}/photos")
    public String photoParLien(@PathVariable Long id, @RequestParam String url, RedirectAttributes flash) {
        api.post("/api/logements/" + id + "/photos", GestionController.corps("url", url));
        libelles.invalider();
        flash.addFlashAttribute("ok", "Photo ajoutée.");
        return "redirect:/gestion/logements/" + id;
    }

    /** Envoi depuis l'appareil : le format est vérifié sur le contenu du fichier, jamais sur son nom. */
    @PostMapping("/{id}/photos/upload")
    public String photoParFichier(@PathVariable Long id, @RequestParam("fichiers") MultipartFile[] fichiers,
                                  RedirectAttributes flash) {
        int ajoutees = 0;
        for (MultipartFile f : fichiers) {
            if (f.isEmpty()) {
                continue;
            }
            String url = enregistrer(f);
            api.post("/api/logements/" + id + "/photos", Map.of("url", url));
            ajoutees++;
        }
        libelles.invalider();
        if (ajoutees == 0) {
            throw new ApiException(400, "Aucun fichier sélectionné.");
        }
        flash.addFlashAttribute("ok", ajoutees + " photo(s) ajoutée(s).");
        return "redirect:/gestion/logements/" + id;
    }

    @PostMapping("/{id}/photos/{photoId}/supprimer")
    @SuppressWarnings("unchecked")
    public String supprimerPhoto(@PathVariable Long id, @PathVariable Long photoId, RedirectAttributes flash) {
        Map<String, Object> l = api.objet("/api/logements/" + id);
        String url = null;
        if (l.get("photos") instanceof List<?> photos) {
            for (Object o : photos) {
                Map<String, Object> p = (Map<String, Object>) o;
                if (String.valueOf(p.get("id")).equals(String.valueOf(photoId))) {
                    url = String.valueOf(p.get("url"));
                }
            }
        }
        api.supprimer("/api/logements/" + id + "/photos/" + photoId);
        supprimerFichier(url);
        libelles.invalider();
        flash.addFlashAttribute("ok", "Photo supprimée.");
        return "redirect:/gestion/logements/" + id;
    }

    private String enregistrer(MultipartFile f) {
        if (f.getSize() > TAILLE_MAX) {
            throw new ApiException(400, "« " + f.getOriginalFilename() + " » dépasse 5 Mo.");
        }
        try {
            byte[] t = new byte[12];
            int n;
            try (InputStream in = f.getInputStream()) {
                n = in.readNBytes(t, 0, 12);
            }
            String ext = extension(t, n);
            if (ext == null) {
                throw new ApiException(400, "Format refusé : seules les images JPEG, PNG, WebP et GIF sont acceptées.");
            }
            Files.createDirectories(dossierPhotos);
            String nom = UUID.randomUUID() + "." + ext;
            f.transferTo(dossierPhotos.resolve(nom));
            return "/uploads/" + nom;
        } catch (IOException e) {
            throw new ApiException(500, "Impossible d'enregistrer la photo sur le serveur.");
        }
    }

    /** Reconnaît le vrai format d'après les premiers octets (signature du fichier). */
    private static String extension(byte[] t, int n) {
        if (n >= 3 && (t[0] & 0xFF) == 0xFF && (t[1] & 0xFF) == 0xD8 && (t[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (n >= 8 && (t[0] & 0xFF) == 0x89 && t[1] == 'P' && t[2] == 'N' && t[3] == 'G') {
            return "png";
        }
        if (n >= 12 && t[0] == 'R' && t[1] == 'I' && t[2] == 'F' && t[3] == 'F' && t[8] == 'W' && t[9] == 'E' && t[10] == 'B' && t[11] == 'P') {
            return "webp";
        }
        if (n >= 6 && t[0] == 'G' && t[1] == 'I' && t[2] == 'F' && t[3] == '8') {
            return "gif";
        }
        return null;
    }

    private void supprimerFichier(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return;
        }
        String nom = url.substring("/uploads/".length());
        if (!NOM_FICHIER.matcher(nom).matches()) {
            return; // jamais de chemin fourni par l'extérieur
        }
        try {
            Files.deleteIfExists(dossierPhotos.resolve(nom));
        } catch (IOException ignored) {
            // le fichier reste sur le disque : sans conséquence pour l'application
        }
    }
}
