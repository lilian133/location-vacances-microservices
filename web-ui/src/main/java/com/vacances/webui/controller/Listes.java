package com.vacances.webui.controller;

import com.vacances.webui.util.Texte;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Filtres et tris communs aux tableaux de réservations et de séjours (client, propriétaire, personnel). */
@Component
public class Listes {

    private final Libelles libelles;

    public Listes(Libelles libelles) {
        this.libelles = libelles;
    }

    private static long num(Object o) {
        return o instanceof Number n ? n.longValue() : 0;
    }

    private static boolean apres(Object date, String borne) {
        return borne == null || borne.isBlank() || Texte.s(date).compareTo(borne) >= 0;
    }

    private static boolean avant(Object date, String borne) {
        return borne == null || borne.isBlank() || Texte.s(date).compareTo(borne) <= 0;
    }

    public List<Map<String, Object>> reservations(List<Map<String, Object>> liste, String q, String statut,
                                                  String du, String au, boolean avecClients) {
        Map<String, String> titres = libelles.titresAnnonces(Libelles.ids(liste, "annonceId"));
        Map<String, String> clients = avecClients ? libelles.nomsClients(Libelles.ids(liste, "clientId")) : Map.of();
        return liste.stream()
                .filter(r -> statut == null || statut.isBlank() || statut.equals(r.get("statut")))
                .filter(r -> apres(r.get("dateArrivee"), du))
                .filter(r -> avant(r.get("dateDepart"), au))
                .filter(r -> Texte.contient(q, r.get("id"), titres.get(String.valueOf(r.get("annonceId"))),
                        clients.get(String.valueOf(r.get("clientId"))), avecClients ? r.get("clientId") : null))
                .sorted(Comparator.comparingLong((Map<String, Object> r) -> num(r.get("id"))).reversed())
                .toList();
    }

    public List<Map<String, Object>> sejours(List<Map<String, Object>> liste, String q, String statut,
                                             String du, String au, boolean avecClients) {
        Map<String, String> noms = libelles.nomsLogements(Libelles.ids(liste, "logementId"));
        Map<String, String> clients = avecClients ? libelles.nomsClients(Libelles.ids(liste, "clientId")) : Map.of();
        return liste.stream()
                .filter(s -> statut == null || statut.isBlank() || statut.equals(s.get("statut")))
                .filter(s -> apres(s.get("dateArrivee"), du))
                .filter(s -> avant(s.get("dateDepart"), au))
                .filter(s -> Texte.contient(q, s.get("id"), s.get("reservationId"), noms.get(String.valueOf(s.get("logementId"))),
                        clients.get(String.valueOf(s.get("clientId"))), avecClients ? s.get("clientId") : null))
                .sorted(Comparator.comparingLong((Map<String, Object> s) -> num(s.get("id"))).reversed())
                .toList();
    }
}
