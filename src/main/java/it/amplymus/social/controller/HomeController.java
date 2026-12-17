package it.amplymus.social.controller;

import it.amplymus.social.service.SocialService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Home: sezione "Scopri" per tutti, sezione "Seguiti" solo per chi ha fatto il login. */
@Controller
public class HomeController {

    /** Quante recensioni mostrare in "Scopri". */
    private static final int RECENSIONI_SCOPRI = 6;

    private final SocialService socialService;

    public HomeController(SocialService socialService) {
        this.socialService = socialService;
    }

    @GetMapping("/")
    public String home(Authentication auth, Model model) {
        String usernameCorrente = auth != null ? auth.getName() : null;   // null = visitatore
        model.addAttribute("paginaAttiva", "home");
        model.addAttribute("scopri", socialService.consultaScopri(RECENSIONI_SCOPRI, usernameCorrente));
        if (usernameCorrente != null) {
            model.addAttribute("seguiti", socialService.consultaSeguiti(usernameCorrente, 0));
            model.addAttribute("seguitiScopri", socialService.usernameSeguiti(usernameCorrente));
        }
        return "home/home";
    }
}
