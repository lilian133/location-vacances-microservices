package com.vacances.webui.controller;

import com.vacances.webui.api.ApiClient;
import com.vacances.webui.api.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cloisonnement par agence : un agent ne peut ouvrir (ni modifier) que ce qui concerne son agence.
 * Les pages et actions identifiées par un numéro dans l'adresse sont vérifiées ici, avant le contrôleur.
 * L'administrateur n'est pas concerné.
 */
@Component
public class PorteeInterceptor implements HandlerInterceptor {

    private static final Pattern LOGEMENT = Pattern.compile("^/gestion/logements/(\\d+)(/.*)?$");
    private static final Pattern ANNONCE = Pattern.compile("^/gestion/annonces/(\\d+)(/.*)?$");
    private static final Pattern RESERVATION = Pattern.compile("^(?:/gestion)?/reservations/(\\d+)(/.*)?$");
    private static final Pattern SEJOUR = Pattern.compile("^(?:/gestion)?/sejours/(\\d+)(/.*)?$");
    private static final Pattern AGENCE = Pattern.compile("^/gestion/agences/(\\d+)(/.*)?$");
    private static final Pattern CLIENT = Pattern.compile("^/gestion/clients/(\\d+)$");
    private static final Pattern PROPRIETAIRE = Pattern.compile("^/gestion/proprietaires/(\\d+)/(modifier|supprimer|compte)$");

    private final Portee portee;
    private final ApiClient api;

    public PorteeInterceptor(Portee portee, ApiClient api) {
        this.portee = portee;
        this.api = api;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if (!portee.limitee()) {
            return true;
        }
        String chemin = req.getRequestURI();
        Matcher m;
        if ((m = LOGEMENT.matcher(chemin)).matches()) {
            portee.exigerLogement(api.objet("/api/logements/" + m.group(1)).get("id"));
        } else if ((m = ANNONCE.matcher(chemin)).matches()) {
            portee.exigerLogement(api.objet("/api/annonces/" + m.group(1)).get("logementId"));
        } else if ((m = RESERVATION.matcher(chemin)).matches()) {
            portee.exigerLogement(api.objet("/api/reservations/" + m.group(1)).get("logementId"));
        } else if ((m = SEJOUR.matcher(chemin)).matches()) {
            portee.exigerLogement(api.objet("/api/sejours/" + m.group(1)).get("logementId"));
        } else if ((m = AGENCE.matcher(chemin)).matches()) {
            if (!m.group(1).equals(String.valueOf(portee.agenceId()))) {
                throw new ApiException(403, "Vous ne gérez pas cette agence.");
            }
        } else if ((m = CLIENT.matcher(chemin)).matches()) {
            if (!portee.clientVisible(m.group(1))) {
                throw new ApiException(403, "Ce client n'a aucune réservation dans votre agence.");
            }
        } else if ((m = PROPRIETAIRE.matcher(chemin)).matches()) {
            if (!portee.proprietaireModifiable(m.group(1))) {
                throw new ApiException(403, "Ce propriétaire a des logements dans d'autres agences : seul l'administrateur peut le modifier.");
            }
        }
        return true;
    }
}
