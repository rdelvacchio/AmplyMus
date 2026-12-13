package it.amplymus.recensioni.controller;

import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.SegnalazioneForm;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Recensioni: scrittura, dettaglio con commenti, modifica ed eliminazione.
 * Scrittura, modifica ed eliminazione richiedono il login (SecurityConfig);
 * che l'utente sia l'autore lo controlla il service.
 */
@Controller
public class RecensioniController {

    private final RecensioniService recensioniService;
    private final CatalogoService catalogoService;

    public RecensioniController(RecensioniService recensioniService, CatalogoService catalogoService) {
        this.recensioniService = recensioniService;
        this.catalogoService = catalogoService;
    }

    /** Pagina con il form "Scrivi una recensione" (si arriva dal pulsante nella scheda). */
    @GetMapping("/{tipo:artista|album|brano}/{idApi}/recensione")
    public String nuova(@PathVariable String tipo, @PathVariable String idApi, Authentication auth, Model model) {
        if (Boolean.TRUE.equals(model.getAttribute("adminCorrente"))) {
            return "redirect:/" + tipo + "/" + idApi;                // gli amministratori non recensiscono
        }
        TipoContenuto t = TipoContenuto.valueOf(tipo.toUpperCase());
        Long gia = recensioniService.idRecensioneDi(auth.getName(), t, idApi);
        if (gia != null) {
            return "redirect:/recensione/" + gia + "/modifica";      // una sola recensione: si modifica quella
        }
        model.addAttribute("recensioneForm", new RecensioneForm());
        return paginaScrivi(t, idApi, model);
    }

    /** POST dal form della pagina "Scrivi una recensione". */
    @PostMapping("/{tipo:artista|album|brano}/{idApi}/recensione")
    public String scrivi(@PathVariable String tipo, @PathVariable String idApi,
                         @Valid @ModelAttribute("recensioneForm") RecensioneForm form, BindingResult errori,
                         Authentication auth, Model model, RedirectAttributes redirect) {
        String scheda = "redirect:/" + tipo + "/" + idApi;
        if (errori.hasErrors()) {
            return paginaScrivi(TipoContenuto.valueOf(tipo.toUpperCase()), idApi, model);   // stessa pagina con gli errori
        }
        try {
            Long id = recensioniService.scriviRecensione(auth.getName(), TipoContenuto.valueOf(tipo.toUpperCase()), idApi, form);
            redirect.addFlashAttribute("messaggio", "Recensione pubblicata.");
            return "redirect:/recensione/" + id;
        } catch (OperazioneNonConsentitaException e) {
            redirect.addFlashAttribute("messaggio", e.getMessage());
            return scheda;
        }
    }

    private String paginaScrivi(TipoContenuto tipo, String idApi, Model model) {
        model.addAttribute("tipo", tipo.name().toLowerCase());
        model.addAttribute("contenutoRecensito", catalogoService.descriviContenuto(tipo, idApi));   // "contenuto" e' gia' il nome di un parametro del layout
        model.addAttribute("azioneRecensione", "/" + tipo.name().toLowerCase() + "/" + idApi + "/recensione");
        return "recensioni/scrivi";
    }

    /** Dettaglio di una recensione con i commenti. Pubblica. */
    @GetMapping("/recensione/{id}")
    public String dettaglio(@PathVariable Long id, Authentication auth, Model model) {
        String usernameCorrente = auth != null ? auth.getName() : null;
        model.addAttribute("recensione", recensioniService.trovaPerId(id, usernameCorrente));
        model.addAttribute("commenti", recensioniService.consultaCommenti(id));
        if (!model.containsAttribute("commentoForm")) model.addAttribute("commentoForm", new CommentoForm());
        if (!model.containsAttribute("segnalazioneForm")) model.addAttribute("segnalazioneForm", new SegnalazioneForm());
        return "recensioni/dettaglio";
    }

    @GetMapping("/recensione/{id}/modifica")
    public String modifica(@PathVariable Long id, Authentication auth, Model model) {
        RecensioneDto r = recensioniService.trovaPerId(id, auth.getName());
        if (!r.autoreUsername().equals(auth.getName())) {
            throw new OperazioneNonConsentitaException("Puoi modificare solo le tue recensioni.");
        }
        if (!model.containsAttribute("recensioneForm")) {
            RecensioneForm form = new RecensioneForm();
            form.setTitolo(r.titolo());
            form.setTesto(r.testo());
            form.setValutazione(r.valutazione());
            model.addAttribute("recensioneForm", form);
        }
        model.addAttribute("recensione", r);
        model.addAttribute("azioneRecensione", "/recensione/" + id + "/modifica");
        return "recensioni/modifica";
    }

    @PostMapping("/recensione/{id}/modifica")
    public String salvaModifica(@PathVariable Long id, @Valid @ModelAttribute("recensioneForm") RecensioneForm form,
                                BindingResult errori, Authentication auth, Model model, RedirectAttributes redirect) {
        if (errori.hasErrors()) {
            model.addAttribute("recensione", recensioniService.trovaPerId(id, auth.getName()));
            model.addAttribute("azioneRecensione", "/recensione/" + id + "/modifica");
            return "recensioni/modifica";
        }
        recensioniService.modificaRecensione(auth.getName(), id, form);
        redirect.addFlashAttribute("messaggio", "Recensione aggiornata.");
        return "redirect:/recensione/" + id;
    }

    @PostMapping("/recensione/{id}/elimina")
    public String elimina(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        recensioniService.eliminaRecensione(auth.getName(), id);
        redirect.addFlashAttribute("messaggio", "Recensione eliminata.");
        return "redirect:/profilo";
    }
}
