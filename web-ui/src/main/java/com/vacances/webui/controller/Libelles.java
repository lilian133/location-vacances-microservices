package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Retrouve le titre d'une annonce, le nom d'un logement, d'un client... à partir de son identifiant.
 * Les réponses sont gardées 60 secondes en mémoire pour ne pas rappeler les services à chaque ligne d'un tableau.
 * Les clés des Map retournées sont des textes, car Thymeleaf lit ${noms['' + r.logementId]}.
 */
@Component
public class Libelles {

    private static final long DUREE_MS = 60_000;

    private record Entree(Map<String, Object> valeur, long expire) {
    }

    private final Map<String, Entree> cache = new ConcurrentHashMap<>();
    private final ApiClient api;

    public Libelles(ApiClient api) {
        this.api = api;
    }

    /** À appeler après une modification pour que les listes affichent aussitôt les nouvelles valeurs. */
    public void invalider() {
        cache.clear();
    }

    private Map<String, Object> charger(String type, Object id, String chemin) {
        if (id == null) {
            return null;
        }
        String cle = type + ":" + id;
        Entree e = cache.get(cle);
        if (e != null && e.expire() > System.currentTimeMillis()) {
            return e.valeur();
        }
        Map<String, Object> valeur;
        try {
            valeur = api.objet(chemin + id);
        } catch (ApiException ex) {
            valeur = null;
        }
        cache.put(cle, new Entree(valeur, System.currentTimeMillis() + DUREE_MS));
        return valeur;
    }

    public Map<String, Object> logement(Object id) {
        return charger("logement", id, "/api/logements/");
    }

    public Map<String, Object> annonce(Object id) {
        return charger("annonce", id, "/api/annonces/");
    }

    /** Réservé aux pages du personnel (GET /api/users/{id} est refusé aux autres rôles). */
    public Map<String, Object> utilisateur(Object id) {
        return charger("user", id, "/api/users/");
    }

    public Map<String, String> titresAnnonces(Collection<Object> ids) {
        Map<String, String> m = new HashMap<>();
        for (Object id : ids) {
            Map<String, Object> a = annonce(id);
            m.put(String.valueOf(id), a == null ? "Annonce " + id : String.valueOf(a.get("titre")));
        }
        return m;
    }

    public Map<String, String> nomsLogements(Collection<Object> ids) {
        Map<String, String> m = new HashMap<>();
        for (Object id : ids) {
            Map<String, Object> l = logement(id);
            m.put(String.valueOf(id), l == null ? "Logement " + id : String.valueOf(l.get("nom")));
        }
        return m;
    }

    public Map<String, String> nomsClients(Collection<Object> ids) {
        Map<String, String> m = new HashMap<>();
        for (Object id : ids) {
            Map<String, Object> u = utilisateur(id);
            m.put(String.valueOf(id), u == null ? "Client n° " + id : u.get("prenom") + " " + u.get("nom"));
        }
        return m;
    }

    /** Adresse de la première photo de chaque logement (texte vide s'il n'y en a pas). */
    @SuppressWarnings("unchecked")
    public Map<String, String> photosLogements(Collection<Object> ids) {
        Map<String, String> m = new HashMap<>();
        for (Object id : ids) {
            Map<String, Object> l = logement(id);
            String url = "";
            if (l != null && l.get("photos") instanceof List<?> photos && !photos.isEmpty()) {
                url = String.valueOf(((Map<String, Object>) photos.get(0)).get("url"));
            }
            m.put(String.valueOf(id), url);
        }
        return m;
    }

    public static List<Object> ids(List<Map<String, Object>> liste, String champ) {
        return liste.stream().map(x -> x.get(champ)).filter(java.util.Objects::nonNull).distinct().toList();
    }
}
