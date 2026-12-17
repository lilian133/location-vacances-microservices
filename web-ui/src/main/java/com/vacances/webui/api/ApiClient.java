package com.vacances.webui.api;

import com.vacances.webui.security.SessionUser;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Unique point d'accès aux API : appelle la gateway en ajoutant le jeton JWT de l'utilisateur connecté.
 * Les réponses JSON sont lues sous forme de Map/List, ce qui évite de dupliquer tous les DTO des services.
 */
@Component
public class ApiClient {

    private static final ParameterizedTypeReference<Map<String, Object>> OBJET = new ParameterizedTypeReference<>() {
    };
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LISTE = new ParameterizedTypeReference<>() {
    };

    private final RestClient rest;

    public ApiClient(RestClient gatewayRestClient) {
        this.rest = gatewayRestClient;
    }

    // ---------- Lectures
    public Map<String, Object> objet(String chemin, Object... params) {
        return appeler(HttpMethod.GET, chemin, paires(params), null, OBJET);
    }

    public List<Map<String, Object>> liste(String chemin, Object... params) {
        List<Map<String, Object>> resultat = appeler(HttpMethod.GET, chemin, paires(params), null, LISTE);
        return resultat == null ? List.of() : resultat;
    }

    // ---------- Écritures
    public Map<String, Object> post(String chemin, Map<String, Object> corps) {
        return appeler(HttpMethod.POST, chemin, Map.of(), corps == null ? Map.of() : corps, OBJET);
    }

    public Map<String, Object> put(String chemin, Map<String, Object> corps) {
        return appeler(HttpMethod.PUT, chemin, Map.of(), corps, OBJET);
    }

    public Map<String, Object> patch(String chemin, Object... params) {
        return appeler(HttpMethod.PATCH, chemin, paires(params), null, OBJET);
    }

    public void supprimer(String chemin) {
        appeler(HttpMethod.DELETE, chemin, Map.of(), null, null);
    }

    // ---------- Outils
    /** Construit une Map à partir de paires nom, valeur. Les valeurs nulles ou vides sont ignorées. */
    public static Map<String, Object> paires(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v != null && !v.toString().isBlank()) {
                m.put(String.valueOf(kv[i]), v);
            }
        }
        return m;
    }

    private <T> T appeler(HttpMethod methode, String chemin, Map<String, Object> params, Object corps,
                          ParameterizedTypeReference<T> type) {
        RestClient.RequestBodySpec spec = rest.method(methode)
                .uri(b -> {
                    b.path(chemin);
                    params.forEach((k, v) -> {
                        if (v instanceof Collection<?> c) {
                            b.queryParam(k, c.toArray());
                        } else {
                            b.queryParam(k, v);
                        }
                    });
                    return b.build();
                })
                .accept(MediaType.APPLICATION_JSON);
        String jeton = jetonCourant();
        if (jeton != null) {
            spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton);
        }
        if (corps != null) {
            spec.contentType(MediaType.APPLICATION_JSON).body(corps);
        }
        return spec.exchange((requete, reponse) -> {
            int code = reponse.getStatusCode().value();
            if (reponse.getStatusCode().isError()) {
                throw new ApiException(code, extraireMessage(code, reponse));
            }
            if (type == null || code == 204) {
                return null;
            }
            return reponse.bodyTo(type);
        });
    }

    private String extraireMessage(int code, RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse reponse) {
        try {
            Map<String, Object> m = reponse.bodyTo(OBJET);
            if (m != null && !m.isEmpty()) {
                if (m.get("erreur") != null) {
                    return m.get("erreur").toString();
                }
                if (code == 400) {
                    return m.entrySet().stream()
                            .map(e -> e.getKey() + " : " + e.getValue())
                            .collect(Collectors.joining(" ; "));
                }
            }
        } catch (Exception ignored) {
            // corps vide ou illisible : message par défaut
        }
        return switch (code) {
            case 400 -> "Données invalides";
            case 401 -> "Authentification requise ou session expirée";
            case 402 -> "Le paiement a été refusé";
            case 403 -> "Accès refusé";
            case 404 -> "Ressource introuvable";
            case 409 -> "Opération impossible : conflit avec l'état actuel";
            case 503 -> "Un service est momentanément indisponible";
            default -> "Erreur inattendue (code " + code + ")";
        };
    }

    private String jetonCourant() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            HttpSession session = sra.getRequest().getSession(false);
            if (session != null && session.getAttribute("user") instanceof SessionUser u) {
                return u.token();
            }
        }
        return null;
    }
}
