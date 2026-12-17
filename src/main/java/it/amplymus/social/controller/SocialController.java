package it.amplymus.social.controller;

import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.SegnalazioneForm;
import it.amplymus.social.service.SocialService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Like, commenti, segnalazioni e follow. Tutti POST e tutti con login. */
@Controller
public class SocialController {

    private final SocialService socialService;

    public SocialController(SocialService socialService) {
        this.socialService = socialService;
    }

    // ------------------------------------------------------------------ like

    /** Dopo il like si torna alla pagina da cui si e' cliccato (home, profilo, scheda...). */
    @PostMapping("/recensione/{id}/like")
    public String like(@PathVariable Long id, Authentication auth,
                       @RequestHeader(value = "Referer", required = false) String provenienza) {
        socialService.aggiungiLike(auth.getName(), id);
        return tornaA(provenienza, "/recensione/" + id);
    }

    @PostMapping("/recensione/{id}/unlike")
    public String unlike(@PathVariable Long id, Authentication auth,
                         @RequestHeader(value = "Referer", required = false) String provenienza) {
        socialService.rimuoviLike(auth.getName(), id);
        return tornaA(provenienza, "/recensione/" + id);
    }

    // ------------------------------------------------------------------ commenti

    @PostMapping("/recensione/{id}/commento")
    public String commenta(@PathVariable Long id, @Valid @ModelAttribute("commentoForm") CommentoForm form,
                           BindingResult errori, Authentication auth, RedirectAttributes redirect) {
        if (errori.hasErrors()) {
            redirect.addFlashAttribute("org.springframework.validation.BindingResult.commentoForm", errori);
            redirect.addFlashAttribute("commentoForm", form);
            return "redirect:/recensione/" + id + "#commenti";
        }
        try {
            socialService.scriviCommento(auth.getName(), id, form);
        } catch (OperazioneNonConsentitaException e) {
            redirect.addFlashAttribute("messaggio", e.getMessage());
        }
        return "redirect:/recensione/" + id + "#commenti";
    }

    @PostMapping("/commento/{idCommento}/elimina")
    public String eliminaCommento(@PathVariable Long idCommento, Authentication auth, RedirectAttributes redirect) {
        Long idRecensione = socialService.eliminaCommento(auth.getName(), idCommento);
        redirect.addFlashAttribute("messaggio", "Commento eliminato.");
        return "redirect:/recensione/" + idRecensione + "#commenti";
    }

    // ------------------------------------------------------------------ segnalazioni

    @PostMapping("/recensione/{id}/segnala")
    public String segnalaRecensione(@PathVariable Long id, @Valid @ModelAttribute SegnalazioneForm form,
                                    BindingResult errori, Authentication auth, RedirectAttributes redirect) {
        if (errori.hasErrors()) {
            redirect.addFlashAttribute("messaggio", "Scrivi il motivo della segnalazione.");
            return "redirect:/recensione/" + id + "#segnala";
        }
        try {
            socialService.segnalaRecensione(auth.getName(), id, form);
            redirect.addFlashAttribute("messaggio", "Segnalazione inviata, grazie: la controlleremo al piu' presto.");
        } catch (OperazioneNonConsentitaException e) {
            redirect.addFlashAttribute("messaggio", e.getMessage());
        }
        return "redirect:/recensione/" + id;
    }

    @PostMapping("/commento/{idCommento}/segnala")
    public String segnalaCommento(@PathVariable Long idCommento, @Valid @ModelAttribute SegnalazioneForm form,
                                  BindingResult errori, Authentication auth, RedirectAttributes redirect) {
        if (errori.hasErrors()) {
            form.setMotivo("Contenuto inappropriato");      // il bottone rapido sui commenti non chiede il motivo
        }
        Long idRecensione = socialService.segnalaCommento(auth.getName(), idCommento, form);
        redirect.addFlashAttribute("messaggio", "Commento segnalato, grazie: lo controlleremo al piu' presto.");
        return "redirect:/recensione/" + idRecensione + "#commenti";
    }

    // ------------------------------------------------------------------ follow

    /** Dal profilo si torna al profilo; dalla sezione "Scopri" della home (torna=scopri) si resta in home. */
    @PostMapping("/profilo/{username}/segui")
    public String segui(@PathVariable String username, Authentication auth, RedirectAttributes redirect,
                        @RequestParam(value = "torna", required = false) String torna) {
        try {
            socialService.follow(auth.getName(), username);
        } catch (OperazioneNonConsentitaException e) {
            redirect.addFlashAttribute("messaggio", e.getMessage());
        }
        return dopoFollow(username, torna);
    }

    @PostMapping("/profilo/{username}/smetti")
    public String smetti(@PathVariable String username, Authentication auth,
                         @RequestParam(value = "torna", required = false) String torna) {
        socialService.unfollow(auth.getName(), username);
        return dopoFollow(username, torna);
    }

    private static String dopoFollow(String username, String torna) {
        return "scopri".equals(torna) ? "redirect:/#scopri" : "redirect:/profilo/" + username;
    }

    /** Torna alla pagina di provenienza solo se e' del nostro sito (mai a un indirizzo esterno). */
    private static String tornaA(String provenienza, String predefinita) {
        if (provenienza != null) {
            try {
                java.net.URI uri = java.net.URI.create(provenienza);
                String percorso = uri.getRawPath();
                if (percorso != null && percorso.startsWith("/") && !percorso.startsWith("//")) {
                    return "redirect:" + percorso + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
                }
            } catch (IllegalArgumentException e) {
                // indirizzo strano: si usa quello predefinito
            }
        }
        return "redirect:" + predefinita;
    }
}
