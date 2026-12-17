package com.vacances.webui.util;

import java.text.Normalizer;
import java.util.Locale;

public final class Texte {

    private Texte() {
    }

    /** Minuscules sans accents : « Marrakéch » et « marrakech » sont considérés égaux. */
    public static String norm(Object o) {
        if (o == null) {
            return "";
        }
        return Normalizer.normalize(o.toString(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    /** Vrai si q est vide ou contenue dans l'une des valeurs. */
    public static boolean contient(String q, Object... valeurs) {
        if (q == null || q.isBlank()) {
            return true;
        }
        String n = norm(q.trim());
        for (Object v : valeurs) {
            if (norm(v).contains(n)) {
                return true;
            }
        }
        return false;
    }

    public static String s(Object o) {
        return o == null ? "" : o.toString();
    }
}
