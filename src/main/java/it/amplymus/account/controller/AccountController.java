package it.amplymus.account.controller;

import it.amplymus.account.dto.ModificaProfiloForm;
import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Gestione del proprio account: modifica profilo ed eliminazione. Solo con login. */
@Controller
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/account/modifica")
    public String modifica(Authentication auth, Model model) {
        Utente u = accountService.trovaEntita(auth.getName());     // dati veri dal database
        ModificaProfiloForm form = new ModificaProfiloForm();
        form.setEmail(u.getEmail());
        form.setBio(u.getBio());
        form.setImmagine(u.getImmagine());
        model.addAttribute("modificaProfiloForm", form);
        model.addAttribute("paginaAttiva", "profilo");
        return "account/modifica-profilo";
    }

    @PostMapping("/account/modifica")
    public String salva(@Valid @ModelAttribute("modificaProfiloForm") ModificaProfiloForm form, BindingResult errori,
                        Authentication auth, Model model, RedirectAttributes redirect) {
        model.addAttribute("paginaAttiva", "profilo");
        if (errori.hasErrors()) {
            return "account/modifica-profilo";
        }
        try {
            accountService.modificaProfilo(auth.getName(), form);
        } catch (OperazioneNonConsentitaException e) {   // email gia' usata da un altro utente
            errori.rejectValue("email", "giaUsata", e.getMessage());
            return "account/modifica-profilo";
        }
        redirect.addFlashAttribute("messaggio", "Profilo aggiornato.");
        return "redirect:/account/modifica";
    }

    @PostMapping("/account/elimina")
    public String elimina(Authentication auth, HttpServletRequest request, HttpServletResponse response,
                          RedirectAttributes redirect) {
        accountService.eliminaAccount(auth.getName());
        new SecurityContextLogoutHandler().logout(request, response, auth);   // l'utente non esiste piu': logout
        redirect.addFlashAttribute("messaggio", "Il tuo account e' stato eliminato.");
        return "redirect:/";
    }
}
