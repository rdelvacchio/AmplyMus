package it.amplymus.common.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Mette nel model di OGNI pagina chi sta navigando, cosi' la navbar sa se mostrare
 * "Accedi" oppure "Il mio profilo" senza che ogni controller debba ricordarselo.
 * Per un visitatore (ospite) Spring passa authentication = null.
 */
@ControllerAdvice
public class UtenteCorrenteAdvice {

    @ModelAttribute("usernameCorrente")
    public String usernameCorrente(Authentication authentication) {
        return authentication != null ? authentication.getName() : null;
    }

    @ModelAttribute("verificatoCorrente")
    public boolean verificatoCorrente(Authentication authentication) {
        return haRuolo(authentication, "ROLE_VERIFICATO");
    }

    @ModelAttribute("adminCorrente")
    public boolean adminCorrente(Authentication authentication) {
        return haRuolo(authentication, "ROLE_ADMIN");
    }

    private boolean haRuolo(Authentication authentication, String ruolo) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(ruolo));
    }
}
