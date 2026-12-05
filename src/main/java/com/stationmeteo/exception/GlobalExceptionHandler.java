package com.stationmeteo.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Gestionnaire global des exceptions MVC pour afficher des erreurs claires a l'utilisateur.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(ResourceNotFoundException ex, Model model) {
        log.warn("Ressource introuvable : {}", ex.getMessage());
        model.addAttribute("activePage", "home");
        model.addAttribute("pageTitle", "Ressource introuvable - StationMeteo-Backend");
        model.addAttribute("errorTitle", "Ressource introuvable");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/error";
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleUnexpected(Exception ex, Model model) {
        log.error("Erreur interne inattendue", ex);
        model.addAttribute("activePage", "home");
        model.addAttribute("pageTitle", "Erreur - StationMeteo-Backend");
        model.addAttribute("errorTitle", "Une erreur est survenue");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/error";
    }
}
