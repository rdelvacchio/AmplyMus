package it.amplymus.account.controller;

import it.amplymus.account.dto.ModificaProfiloForm;
import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.service.AccountService;
import it.amplymus.testutil.Entita;
import it.amplymus.config.SecurityConfig;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.testutil.Dto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({AccountController.class, AuthController.class})
@Import(SecurityConfig.class)
class AccountControllerTest {

    private static final String PWD = "Password1!";

    @Autowired MockMvc mvc;
    @MockitoBean AccountService account;

    // ---------------------------------------------------------------- login e registrazione

    @Test
    void login() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("account/login"));
    }

    @Test
    void paginaRegistrazione() throws Exception {
        mvc.perform(get("/registrazione")).andExpect(status().isOk())
                .andExpect(view().name("account/registrazione"))
                .andExpect(model().attributeExists("registrazioneForm"));
    }

    @Test
    void registraOk() throws Exception {
        mvc.perform(post("/registrazione").with(csrf())
                        .param("username", "nuovo.utente").param("email", "nuovo@example.com")
                        .param("password", PWD).param("confermaPassword", PWD))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("messaggio", "Registrazione completata: ora puoi accedere."));
        verify(account).registra(any(RegistrazioneForm.class));
    }

    @Test
    void passwordDiverse() throws Exception {
        mvc.perform(post("/registrazione").with(csrf())
                        .param("username", "nuovo.utente").param("email", "nuovo@example.com")
                        .param("password", PWD).param("confermaPassword", "Altra1!xx"))
                .andExpect(status().isOk()).andExpect(view().name("account/registrazione"))
                .andExpect(model().attributeHasFieldErrors("registrazioneForm", "confermaPassword"));
        verifyNoInteractions(account);
    }

    @Test
    void campiVuoti() throws Exception {
        mvc.perform(post("/registrazione").with(csrf()))
                .andExpect(status().isOk()).andExpect(view().name("account/registrazione"))
                .andExpect(model().attributeHasFieldErrors("registrazioneForm", "username", "email", "password"));
        verifyNoInteractions(account);
    }

    @Test
    void datiGiaUsati() throws Exception {
        when(account.registra(any())).thenThrow(new OperazioneNonConsentitaException("Username gia' in uso"));
        mvc.perform(post("/registrazione").with(csrf())
                        .param("username", "giulia.rossi").param("email", "g@example.com")
                        .param("password", PWD).param("confermaPassword", PWD))
                .andExpect(status().isOk()).andExpect(view().name("account/registrazione"))
                .andExpect(model().attributeHasErrors("registrazioneForm"));
    }

    // ---------------------------------------------------------------- modifica profilo

    @Test
    void modificaOspite() throws Exception {
        mvc.perform(get("/account/modifica")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(account);
    }

    @Test
    @WithMockUser("giulia.rossi")
    void paginaModifica() throws Exception {
        var u = Entita.utente(1L, "giulia.rossi");
        u.setBio("Ciao");
        when(account.trovaEntita("giulia.rossi")).thenReturn(u);
        mvc.perform(get("/account/modifica")).andExpect(status().isOk())
                .andExpect(view().name("account/modifica-profilo"))
                .andExpect(model().attribute("modificaProfiloForm", hasProperty("email", is("giulia.rossi@example.com"))))
                .andExpect(model().attribute("modificaProfiloForm", hasProperty("bio", is("Ciao"))));
    }

    @Test
    @WithMockUser("giulia.rossi")
    void salvaOk() throws Exception {
        mvc.perform(post("/account/modifica").with(csrf()).param("email", "nuova@example.com").param("bio", "bio"))
                .andExpect(redirectedUrl("/account/modifica"))
                .andExpect(flash().attribute("messaggio", "Profilo aggiornato."));
        verify(account).modificaProfilo(eq("giulia.rossi"), any(ModificaProfiloForm.class));
    }

    @Test
    @WithMockUser("giulia.rossi")
    void salvaNonValido() throws Exception {
        mvc.perform(post("/account/modifica").with(csrf()).param("email", "non-una-email"))
                .andExpect(status().isOk()).andExpect(view().name("account/modifica-profilo"))
                .andExpect(model().attributeHasFieldErrors("modificaProfiloForm", "email"));
        verifyNoInteractions(account);
    }

    @Test
    @WithMockUser("giulia.rossi")
    void emailOccupata() throws Exception {
        when(account.modificaProfilo(eq("giulia.rossi"), any())).thenThrow(new OperazioneNonConsentitaException("Email gia' usata"));
        mvc.perform(post("/account/modifica").with(csrf()).param("email", "marco@example.com"))
                .andExpect(status().isOk()).andExpect(view().name("account/modifica-profilo"))
                .andExpect(model().attributeHasFieldErrorCode("modificaProfiloForm", "email", "giaUsata"));
    }

    @Test
    @WithMockUser("giulia.rossi")
    void elimina() throws Exception {
        mvc.perform(post("/account/elimina").with(csrf())).andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("messaggio", "Il tuo account e' stato eliminato."));
        verify(account).eliminaAccount("giulia.rossi");
    }
}
