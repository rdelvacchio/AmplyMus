package it.amplymus.moderazione.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Accesso all'area riservata. Mostra solo la pagina: il POST su /admin/login
 * e il logout li gestisce Spring Security (vedi SecurityConfig, catena "admin").
 */
@Controller
public class AdminLoginController {

    @GetMapping("/admin/login")
    public String login() {
        return "moderazione/login";
    }
}
