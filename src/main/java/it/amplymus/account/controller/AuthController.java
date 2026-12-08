package it.amplymus.account.controller;

import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Pagine di login e registrazione.
 * Il POST di /login NON e' qui: lo gestisce Spring Security (vedi SecurityConfig).
 */
@Controller
public class AuthController {

    private final AccountService accountService;

    public AuthController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/login")
    public String login() {
        return "account/login";
    }

    @GetMapping("/registrazione")
    public String registrazione(Model model) {
        model.addAttribute("registrazioneForm", new RegistrazioneForm());
        return "account/registrazione";
    }

    @PostMapping("/registrazione")
    public String registra(@Valid @ModelAttribute("registrazioneForm") RegistrazioneForm form,
                           BindingResult errori, RedirectAttributes redirect) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfermaPassword())) {
            errori.rejectValue("confermaPassword", "diverse", "Le due password non coincidono");
        }
        if (errori.hasErrors()) {
            return "account/registrazione";      // stessa pagina, con i messaggi sotto i campi
        }
        try {
            accountService.registra(form);
        } catch (OperazioneNonConsentitaException e) {   // username o email gia' usati
            errori.reject("registrazione", e.getMessage());
            return "account/registrazione";
        }
        redirect.addFlashAttribute("messaggio", "Registrazione completata: ora puoi accedere.");
        return "redirect:/login";
    }
}
