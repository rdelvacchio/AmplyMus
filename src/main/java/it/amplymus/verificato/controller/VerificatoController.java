package it.amplymus.verificato.controller;

import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.verificato.dto.PlaylistDto;
import it.amplymus.verificato.dto.PlaylistForm;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
import it.amplymus.verificato.service.VerificatoService;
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
 * Richiesta di verifica, playlist e preferiti.
 * Le playlist si possono VEDERE da tutti; crearle e modificarle richiede ROLE_VERIFICATO (SecurityConfig).
 */
@Controller
public class VerificatoController {

    private final VerificatoService verificatoService;

    public VerificatoController(VerificatoService verificatoService) {
        this.verificatoService = verificatoService;
    }

    // ------------------------------------------------------------------ richiesta di verifica

    @GetMapping("/verifica")
    public String richiesta(Authentication auth, Model model) {
        model.addAttribute("richiestaVerificaForm", new RichiestaVerificaForm());
        model.addAttribute("richiestaInAttesa", verificatoService.haRichiestaInAttesa(auth.getName()));
        model.addAttribute("giaVerificato", verificatoService.haBadge(auth.getName()));
        return "verificato/richiesta";
    }

    @PostMapping("/verifica")
    public String inviaRichiesta(@Valid @ModelAttribute("richiestaVerificaForm") RichiestaVerificaForm form,
                                 BindingResult errori, Authentication auth, Model model, RedirectAttributes redirect) {
        if (errori.hasErrors()) {
            model.addAttribute("richiestaInAttesa", false);
            model.addAttribute("giaVerificato", false);
            return "verificato/richiesta";
        }
        try {
            verificatoService.inviaRichiestaVerifica(auth.getName(), form);
            redirect.addFlashAttribute("messaggio", "Richiesta inviata: ti avviseremo quando sara' valutata.");
        } catch (OperazioneNonConsentitaException e) {
            redirect.addFlashAttribute("messaggio", e.getMessage());
        }
        return "redirect:/profilo";
    }

    // ------------------------------------------------------------------ playlist

    @GetMapping("/playlist/{id}")
    public String playlist(@PathVariable Long id, Model model) {
        model.addAttribute("playlist", verificatoService.trovaPlaylist(id));
        return "verificato/playlist";
    }

    @GetMapping("/playlist/nuova")
    public String nuova(Model model) {
        model.addAttribute("playlistForm", new PlaylistForm());
        model.addAttribute("azionePlaylist", "/playlist/nuova");
        return "verificato/playlist-form";
    }

    @PostMapping("/playlist/nuova")
    public String crea(@Valid @ModelAttribute("playlistForm") PlaylistForm form, BindingResult errori,
                       Authentication auth, Model model, RedirectAttributes redirect) {
        if (errori.hasErrors()) {
            model.addAttribute("azionePlaylist", "/playlist/nuova");
            return "verificato/playlist-form";
        }
        Long id = verificatoService.creaPlaylist(auth.getName(), form);
        redirect.addFlashAttribute("messaggio", "Playlist creata: aggiungi i brani dalla loro pagina.");
        return "redirect:/playlist/" + id;
    }

    @GetMapping("/playlist/{id}/rinomina")
    public String rinomina(@PathVariable Long id, Authentication auth, Model model) {
        PlaylistDto p = verificatoService.trovaPlaylist(id);
        if (!p.autoreUsername().equals(auth.getName())) {
            throw new OperazioneNonConsentitaException("Puoi modificare solo le tue playlist.");
        }
        PlaylistForm form = new PlaylistForm();
        form.setTitolo(p.titolo());
        model.addAttribute("playlistForm", form);
        model.addAttribute("idPlaylist", id);
        model.addAttribute("azionePlaylist", "/playlist/" + id + "/rinomina");
        return "verificato/playlist-form";
    }

    @PostMapping("/playlist/{id}/rinomina")
    public String salvaNome(@PathVariable Long id, @Valid @ModelAttribute("playlistForm") PlaylistForm form,
                            BindingResult errori, Authentication auth, Model model, RedirectAttributes redirect) {
        if (errori.hasErrors()) {
            model.addAttribute("idPlaylist", id);
            model.addAttribute("azionePlaylist", "/playlist/" + id + "/rinomina");
            return "verificato/playlist-form";
        }
        verificatoService.rinominaPlaylist(auth.getName(), id, form);
        redirect.addFlashAttribute("messaggio", "Playlist rinominata.");
        return "redirect:/playlist/" + id;
    }

    @PostMapping("/playlist/{id}/elimina")
    public String elimina(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        verificatoService.eliminaPlaylist(auth.getName(), id);
        redirect.addFlashAttribute("messaggio", "Playlist eliminata.");
        return "redirect:/profilo#playlist";
    }

    @PostMapping("/playlist/{id}/aggiungi/{idApiBrano}")
    public String aggiungiBrano(@PathVariable Long id, @PathVariable String idApiBrano, Authentication auth,
                                RedirectAttributes redirect) {
        try {
            verificatoService.aggiungiBrano(auth.getName(), id, idApiBrano);
            redirect.addFlashAttribute("messaggio", "Brano aggiunto alla playlist.");
        } catch (OperazioneNonConsentitaException e) {
            redirect.addFlashAttribute("messaggio", e.getMessage());
        }
        return "redirect:/brano/" + idApiBrano;
    }

    @PostMapping("/playlist/{id}/rimuovi/{idApiBrano}")
    public String rimuoviBrano(@PathVariable Long id, @PathVariable String idApiBrano, Authentication auth,
                               RedirectAttributes redirect) {
        verificatoService.rimuoviBrano(auth.getName(), id, idApiBrano);
        redirect.addFlashAttribute("messaggio", "Brano rimosso dalla playlist.");
        return "redirect:/playlist/" + id;
    }

    // ------------------------------------------------------------------ preferiti

    @PostMapping("/preferiti/{tipo:artista|album|brano}/{idApi}")
    public String aggiungiPreferito(@PathVariable String tipo, @PathVariable String idApi, Authentication auth,
                                    RedirectAttributes redirect) {
        verificatoService.aggiungiPreferito(auth.getName(), TipoContenuto.valueOf(tipo.toUpperCase()), idApi);
        redirect.addFlashAttribute("messaggio", "Aggiunto ai preferiti.");
        return "redirect:/" + tipo + "/" + idApi;
    }

    @PostMapping("/preferiti/{tipo:artista|album|brano}/{idApi}/rimuovi")
    public String rimuoviPreferito(@PathVariable String tipo, @PathVariable String idApi, Authentication auth,
                                   RedirectAttributes redirect) {
        verificatoService.rimuoviPreferito(auth.getName(), TipoContenuto.valueOf(tipo.toUpperCase()), idApi);
        redirect.addFlashAttribute("messaggio", "Rimosso dai preferiti.");
        return "redirect:/" + tipo + "/" + idApi;
    }
}
