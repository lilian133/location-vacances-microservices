package com.vacances.webui.util;

import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Pagination côté web-ui : les services renvoient des listes complètes, on les découpe ici. */
public final class Pages {

    private Pages() {
    }

    public static class Page {
        private final List<Map<String, Object>> elements;
        private final int page;
        private final int pages;
        private final int total;
        private final int debut;
        private final int fin;
        private final String base;

        Page(List<Map<String, Object>> elements, int page, int pages, int total, int debut, int fin, String base) {
            this.elements = elements;
            this.page = page;
            this.pages = pages;
            this.total = total;
            this.debut = debut;
            this.fin = fin;
            this.base = base;
        }

        public List<Map<String, Object>> getElements() {
            return elements;
        }

        public int getPage() {
            return page;
        }

        public int getPages() {
            return pages;
        }

        public int getTotal() {
            return total;
        }

        public int getDebut() {
            return debut;
        }

        public int getFin() {
            return fin;
        }

        /** Début de l'adresse d'une page, filtres conservés : /gestion/reservations?q=abc&amp; */
        public String getBase() {
            return base;
        }

        public boolean isVide() {
            return total == 0;
        }

        /** Numéros à afficher ; 0 représente « … ». */
        public List<Integer> getNumeros() {
            List<Integer> n = new ArrayList<>();
            int dernier = 0;
            for (int i = 1; i <= pages; i++) {
                if (i == 1 || i == pages || Math.abs(i - page) <= 1) {
                    if (dernier != 0 && i - dernier > 1) {
                        n.add(0);
                    }
                    n.add(i);
                    dernier = i;
                }
            }
            return n;
        }
    }

    public static Page paginer(List<Map<String, Object>> tout, int page, int taille, String chemin, Map<String, Object> filtres) {
        int total = tout.size();
        int pages = Math.max(1, (int) Math.ceil(total / (double) taille));
        int p = Math.min(Math.max(1, page), pages);
        int d = (p - 1) * taille;
        int f = Math.min(total, d + taille);
        StringBuilder base = new StringBuilder(chemin).append('?');
        for (Map.Entry<String, Object> e : filtres.entrySet()) {
            Object v = e.getValue();
            if (v instanceof Collection<?> c) {
                c.forEach(x -> ajouter(base, e.getKey(), x));
            } else {
                ajouter(base, e.getKey(), v);
            }
        }
        return new Page(tout.subList(d, f), p, pages, total, total == 0 ? 0 : d + 1, f, base.toString());
    }

    private static void ajouter(StringBuilder base, String cle, Object valeur) {
        if (valeur != null && !valeur.toString().isBlank()) {
            base.append(cle).append('=').append(UriUtils.encodeQueryParam(valeur.toString(), StandardCharsets.UTF_8)).append('&');
        }
    }
}
