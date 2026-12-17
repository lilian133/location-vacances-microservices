package com.vacances.webui.config;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Petits formateurs utilisés dans les pages : ${@fmt.prix(x)}, ${@fmt.dt(x)}, ${@fmt.badge(x)}... */
@Component("fmt")
public class Fmt {

    public String prix(Object n) {
        if (n == null) {
            return "-";
        }
        try {
            return String.format(Locale.FRANCE, "%,.2f MAD", Double.parseDouble(n.toString()));
        } catch (NumberFormatException e) {
            return n.toString();
        }
    }

    /** 2026-12-20T14:30:12.123 devient 20/12/2026 14:30. */
    public String dt(Object s) {
        if (s == null) {
            return "-";
        }
        String t = s.toString();
        if (t.length() >= 16 && t.charAt(10) == 'T') {
            return date(t.substring(0, 10)) + " " + t.substring(11, 16);
        }
        return t;
    }

    /** 2026-12-20 devient 20/12/2026. */
    public String date(Object s) {
        if (s == null) {
            return "-";
        }
        String t = s.toString();
        if (t.length() >= 10 && t.charAt(4) == '-') {
            return t.substring(8, 10) + "/" + t.substring(5, 7) + "/" + t.substring(0, 4);
        }
        return t;
    }

    public long nuits(Object arrivee, Object depart) {
        try {
            return ChronoUnit.DAYS.between(LocalDate.parse(arrivee.toString()), LocalDate.parse(depart.toString()));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public String badge(Object statut) {
        if (statut == null) {
            return "secondary";
        }
        return switch (statut.toString()) {
            case "CONFIRMEE", "PAYE", "PUBLIEE", "TERMINE", "DISPONIBLE" -> "success";
            case "EN_ATTENTE", "A_VENIR", "BROUILLON", "BLOQUEE" -> "warning";
            case "EN_COURS" -> "info";
            case "ANNULEE", "ECHOUE", "RETIREE" -> "danger";
            default -> "secondary";
        };
    }

    public String etoiles(Object note) {
        if (note == null) {
            return "";
        }
        int n = Math.max(0, Math.min(5, ((Number) note).intValue()));
        return "★".repeat(n) + "☆".repeat(5 - n);
    }

    public String statut(Object s) {
        if (s == null) {
            return "";
        }
        String t = s.toString().replace('_', ' ').toLowerCase(Locale.FRANCE);
        return t.substring(0, 1).toUpperCase(Locale.FRANCE) + t.substring(1);
    }

    /** Icône Bootstrap Icons selon le type de logement. */
    public String icone(Object type) {
        if (type == null) {
            return "bi-house-heart-fill";
        }
        return switch (type.toString()) {
            case "APPARTEMENT" -> "bi-building";
            case "RIAD" -> "bi-moon-stars-fill";
            case "STUDIO" -> "bi-door-open-fill";
            case "MAISON" -> "bi-house-door-fill";
            default -> "bi-house-heart-fill";
        };
    }

    public String initiales(Object prenom, Object nom) {
        String p = prenom == null || prenom.toString().isBlank() ? "" : prenom.toString().substring(0, 1);
        String n = nom == null || nom.toString().isBlank() ? "" : nom.toString().substring(0, 1);
        return (p + n).toUpperCase(Locale.FRANCE);
    }

    public String roleLibelle(Object role) {
        if (role == null) {
            return "";
        }
        return switch (role.toString()) {
            case "ADMIN" -> "Administrateur";
            case "AGENT" -> "Agent";
            case "PROPRIETAIRE" -> "Propriétaire";
            case "CLIENT" -> "Client";
            default -> role.toString();
        };
    }
}
