package com.vacances.webui.controller;

/** Redirection vers une adresse interne uniquement (empêche les redirections vers un site extérieur). */
final class Redir {

    private Redir() {
    }

    static String vers(String retour, String defaut) {
        boolean sure = retour != null && retour.startsWith("/") && !retour.startsWith("//")
                && !retour.contains("\\") && !retour.contains(":") && !retour.contains("\r") && !retour.contains("\n");
        return "redirect:" + (sure ? retour : defaut);
    }
}
