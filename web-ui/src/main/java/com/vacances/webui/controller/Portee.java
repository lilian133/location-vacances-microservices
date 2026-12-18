package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import com.vacances.webui.security.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Périmètre de l'utilisateur connecté : l'administrateur voit tout, un agent ne voit que les données de son agence
 * (logements, annonces, réservations, séjours et clients qui y sont liés).
 * Le lien se fait par le logement : réservation → logement → agence.
 */
@Component
public class Portee {

    private static final String ATTR = "portee.logements";

    private final ApiClient api;

    public Portee(ApiClient api) {
        this.api = api;
    }

    private HttpServletRequest requete() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }

    public SessionUser courant() {
        HttpSession s = requete().getSession(false);
        return s == null ? null : (SessionUser) s.getAttribute("user");
    }

    /** Vrai pour un agent : ses données sont limitées à son agence. */
    public boolean limitee() {
        SessionUser u = courant();
        return u != null && u.isAgent();
    }

    public Long agenceId() {
        SessionUser u = courant();
        return u == null ? null : u.getAgenceId();
    }

    /** Logements visibles : tous pour l'administrateur, ceux de l'agence pour un agent. */
    public List<Map<String, Object>> logements() {
        if (!limitee()) {
            return api.liste("/api/logements");
        }
        Long agence = agenceId();
        return agence == null ? List.of() : api.liste("/api/logements", "agenceId", agence);
    }

    /** Identifiants (texte) des logements de l'agence ; mis en cache le temps de la requête. */
    @SuppressWarnings("unchecked")
    public Set<String> idsLogements() {
        HttpServletRequest req = requete();
        Set<String> ids = (Set<String>) req.getAttribute(ATTR);
        if (ids == null) {
            ids = new HashSet<>();
            for (Map<String, Object> l : logements()) {
                ids.add(String.valueOf(l.get("id")));
            }
            req.setAttribute(ATTR, ids);
        }
        return ids;
    }

    public boolean logementVisible(Object logementId) {
        return !limitee() || (logementId != null && idsLogements().contains(String.valueOf(logementId)));
    }

    public void exigerLogement(Object logementId) {
        if (!logementVisible(logementId)) {
            throw new ApiException(403, "Ce logement appartient à une autre agence.");
        }
    }

    /** Ne garde que les éléments dont le champ indiqué (logementId) désigne un logement visible. */
    public List<Map<String, Object>> reduire(List<Map<String, Object>> liste, String champ) {
        if (!limitee()) {
            return liste;
        }
        Set<String> ids = idsLogements();
        return liste.stream().filter(x -> ids.contains(String.valueOf(x.get(champ)))).toList();
    }

    public List<Map<String, Object>> reservations() {
        return reduire(api.liste("/api/reservations"), "logementId");
    }

    public List<Map<String, Object>> sejours() {
        return reduire(api.liste("/api/sejours"), "logementId");
    }

    public List<Map<String, Object>> annonces() {
        // /gestion : toutes les annonces, brouillons et annonces retirées compris
        return reduire(api.liste("/api/annonces/gestion"), "logementId");
    }

    /** Un client est visible s'il a au moins une réservation dans le périmètre. */
    public boolean clientVisible(Object clientId) {
        if (!limitee()) {
            return true;
        }
        String id = String.valueOf(clientId);
        return reservations().stream().anyMatch(r -> id.equals(String.valueOf(r.get("clientId"))));
    }

    /**
     * Un agent peut modifier la fiche d'un propriétaire si tous les logements de ce propriétaire sont dans son agence
     * (ou s'il n'en a pas encore). Un propriétaire présent dans plusieurs agences se modifie par l'administrateur.
     */
    public boolean proprietaireModifiable(Object proprietaireId) {
        if (!limitee()) {
            return true;
        }
        Set<String> miens = idsLogements();
        return api.liste("/api/logements", "proprietaireId", proprietaireId).stream()
                .allMatch(l -> miens.contains(String.valueOf(l.get("id"))));
    }
}
