package it.amplymus.moderazione.controller;

import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.moderazione.service.ModerazioneService;
import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Area riservata: segnalazioni e richieste di verifica. Solo ROLE_ADMIN. */
@Controller
public class ModerazioneController {

    private final ModerazioneService moderazioneService;

    public ModerazioneController(ModerazioneService moderazioneService) {
        this.moderazioneService = moderazioneService;
    }

    @GetMapping("/admin")
    public String segnalazioni(Model model) {
        List<SegnalazioneDto> segnalazioni = moderazioneService.consultaSegnalazioni();
        model.addAttribute("paginaAttiva", "admin");
        model.addAttribute("sezione", "segnalazioni");
        model.addAttribute("segnalazioni", segnalazioni);
        model.addAttribute("numeroSegnalazioni", segnalazioni.size());
        model.addAttribute("numeroRichieste", moderazioneService.consultaRichiesteVerifica().size());
        return "moderazione/segnalazioni";
    }

    @GetMapping("/admin/richieste")
    public String richieste(Model model) {
        List<RichiestaVerificaDto> richieste = moderazioneService.consultaRichiesteVerifica();
        model.addAttribute("paginaAttiva", "admin");
        model.addAttribute("sezione", "richieste");
        model.addAttribute("richieste", richieste);
        model.addAttribute("numeroRichieste", richieste.size());
        model.addAttribute("numeroSegnalazioni", moderazioneService.consultaSegnalazioni().size());
        return "moderazione/richieste";
    }

    @PostMapping("/admin/segnalazioni/{id}/archivia")
    public String archivia(@PathVariable Long id, RedirectAttributes r) {
        moderazioneService.rimuoviSegnalazione(id);
        r.addFlashAttribute("messaggio", "Segnalazione archiviata.");
        return "redirect:/admin";
    }

    @PostMapping("/admin/recensioni/{id}/rimuovi")
    public String rimuoviRecensione(@PathVariable Long id, RedirectAttributes r) {
        moderazioneService.rimuoviRecensione(id);
        r.addFlashAttribute("messaggio", "Recensione rimossa.");
        return "redirect:/admin";
    }

    @PostMapping("/admin/commenti/{id}/rimuovi")
    public String rimuoviCommento(@PathVariable Long id, RedirectAttributes r) {
        moderazioneService.rimuoviCommento(id);
        r.addFlashAttribute("messaggio", "Commento rimosso.");
        return "redirect:/admin";
    }

    @PostMapping("/admin/utenti/{username}/rimuovi")
    public String rimuoviUtente(@PathVariable String username, RedirectAttributes r) {
        try {
            moderazioneService.rimuoviUtente(username);
            r.addFlashAttribute("messaggio", "Utente " + username + " rimosso con tutti i suoi contenuti.");
        } catch (OperazioneNonConsentitaException e) {
            r.addFlashAttribute("messaggio", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/richieste/{id}/approva")
    public String approva(@PathVariable Long id, RedirectAttributes r) {
        try {
            moderazioneService.approvaVerifica(id);
            r.addFlashAttribute("messaggio", "Richiesta approvata: l'utente ora e' verificato.");
        } catch (OperazioneNonConsentitaException e) {
            r.addFlashAttribute("messaggio", e.getMessage());
        }
        return "redirect:/admin/richieste";
    }

    @PostMapping("/admin/richieste/{id}/rifiuta")
    public String rifiuta(@PathVariable Long id, RedirectAttributes r) {
        moderazioneService.rifiutaVerifica(id);
        r.addFlashAttribute("messaggio", "Richiesta rifiutata.");
        return "redirect:/admin/richieste";
    }
}
