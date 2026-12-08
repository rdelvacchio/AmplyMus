package it.amplymus.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Trasforma le eccezioni dei service in pagine di errore leggibili (templates/error/...). */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RisorsaNonTrovataException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String nonTrovato(RisorsaNonTrovataException e, Model model) {
        model.addAttribute("dettaglio", e.getMessage());
        return "error/404";
    }

    /** Regola violata che il controller non gestisce da se' (es. modificare la recensione di un altro). */
    @ExceptionHandler(OperazioneNonConsentitaException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String nonConsentito(OperazioneNonConsentitaException e, Model model) {
        model.addAttribute("dettaglio", e.getMessage());
        return "error/403";
    }

    @ExceptionHandler(ServizioEsternoNonDisponibileException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public String catalogoNonDisponibile(Model model) {
        model.addAttribute("dettaglio", "Il catalogo musicale non risponde. Riprova tra poco.");
        return "error/503";
    }
}
