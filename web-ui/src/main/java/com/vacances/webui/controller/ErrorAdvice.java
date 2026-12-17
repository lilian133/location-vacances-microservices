package com.vacances.webui.controller;

import com.vacances.webui.api.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;
import java.util.Map;

/**
 * Traduit les erreurs de l'API en message pour l'utilisateur :
 * après une action (POST), retour à la page précédente avec un message ; pour une page (GET), page d'erreur.
 */
@ControllerAdvice
public class ErrorAdvice {

    @ExceptionHandler(ApiException.class)
    public ModelAndView apiErreur(ApiException e, HttpServletRequest req, HttpServletResponse res) {
        // Jeton expiré : on referme la session et on renvoie vers la connexion
        if (e.getStatus() == 401) {
            HttpSession session = req.getSession(false);
            if (session != null && session.getAttribute("user") != null) {
                session.invalidate();
                return new ModelAndView("redirect:/connexion?expiree");
            }
        }
        return traiter(e.getStatus(), e.getMessage(), req, res);
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ModelAndView passerelleIndisponible(HttpServletRequest req, HttpServletResponse res) {
        return traiter(503, "La passerelle (gateway) est injoignable. Vérifiez que les services sont démarrés.", req, res);
    }

    private ModelAndView traiter(int statut, String message, HttpServletRequest req, HttpServletResponse res) {
        if (!"GET".equals(req.getMethod())) {
            RequestContextUtils.getOutputFlashMap(req).put("erreur", message);
            return new ModelAndView("redirect:" + retour(req));
        }
        res.setStatus(statut >= 400 && statut < 600 ? statut : HttpStatus.INTERNAL_SERVER_ERROR.value());
        ModelAndView mv = new ModelAndView("error/erreur");
        mv.addAllObjects(Map.of("statut", statut, "message", message));
        HttpSession session = req.getSession(false);
        if (session != null) {
            // Les @ModelAttribute de ModelAdvice ne s'appliquent pas aux gestionnaires d'erreurs
            mv.addObject("user", session.getAttribute("user"));
            mv.addObject("csrf", session.getAttribute("csrf"));
        }
        mv.addObject("nonLues", 0);
        mv.addObject("chemin", req.getRequestURI());
        return mv;
    }

    /** Retourne le chemin de la page d'origine, uniquement si elle appartient à ce site. */
    private String retour(HttpServletRequest req) {
        String referer = req.getHeader("Referer");
        if (referer != null) {
            try {
                URI uri = URI.create(referer);
                if (req.getServerName().equals(uri.getHost()) && uri.getRawPath() != null) {
                    return uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
                }
            } catch (IllegalArgumentException ignored) {
                // adresse invalide : retour à l'accueil
            }
        }
        return "/";
    }
}
