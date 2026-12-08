package it.amplymus.social.controller;

import it.amplymus.social.dto.ProfiloDto;
import it.amplymus.social.service.SocialService;
import it.amplymus.verificato.service.VerificatoService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Profilo utente; per i verificati anche statistiche, playlist e preferiti. */
@Controller
public class ProfiloController {

    private final SocialService socialService;
    private final VerificatoService verificatoService;

    public ProfiloController(SocialService socialService, VerificatoService verificatoService) {
        this.socialService = socialService;
        this.verificatoService = verificatoService;
    }

    /** "Il mio profilo": serve il login, poi rimanda al proprio profilo pubblico. */
    @GetMapping("/profilo")
    public String mioProfilo(Authentication auth) {
        return "redirect:/profilo/" + auth.getName();
    }

    @GetMapping("/profilo/{username}")
    public String profilo(@PathVariable String username, Authentication auth, Model model) {
        String usernameCorrente = auth != null ? auth.getName() : null;
        ProfiloDto profilo = socialService.consultaProfilo(username, usernameCorrente);
        String u = profilo.utente().username();
        model.addAttribute("profilo", profilo);
        model.addAttribute("paginaAttiva", profilo.profiloProprio() ? "profilo" : null);
        if (profilo.utente().verificato()) {
            model.addAttribute("statistiche", verificatoService.consultaStatistiche(u));
            model.addAttribute("playlist", verificatoService.consultaPlaylist(u));
            model.addAttribute("preferiti", verificatoService.consultaPreferiti(u));
        }
        return "social/profilo";
    }
}
