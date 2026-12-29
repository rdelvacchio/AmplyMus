package it.amplymus.moderazione.controller;

import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.config.SecurityConfig;
import it.amplymus.moderazione.service.ModerazioneService;
import it.amplymus.testutil.Dto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ModerazioneController.class, AdminLoginController.class})
@Import(SecurityConfig.class)
class ModerazioneControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ModerazioneService moderazione;

    @Test
    void paginaLogin() throws Exception {
        mvc.perform(get("/admin/login")).andExpect(status().isOk()).andExpect(view().name("moderazione/login"));
    }

    @Test
    void ospiteAlLogin() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));
        verifyNoInteractions(moderazione);
    }

    @Test
    @WithMockUser(roles = "VERIFICATO")
    void nonAdmin() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void segnalazioni() throws Exception {
        when(moderazione.consultaSegnalazioni()).thenReturn(List.of(Dto.segnalazione(1L),
                new it.amplymus.social.dto.SegnalazioneDto(2L, "Offese", Dto.DATA, "luca.moretti",
                        "COMMENTO", 9L, 7L, "Commento", "sara.conti")));
        when(moderazione.consultaRichiesteVerifica()).thenReturn(List.of(Dto.richiesta(3L)));
        mvc.perform(get("/admin")).andExpect(status().isOk())
                .andExpect(view().name("moderazione/segnalazioni"))
                .andExpect(model().attribute("numeroSegnalazioni", 2))
                .andExpect(model().attribute("numeroRichieste", 1));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void segnalazioniVuote() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isOk())
                .andExpect(model().attribute("numeroSegnalazioni", 0));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void richieste() throws Exception {
        when(moderazione.consultaRichiesteVerifica()).thenReturn(List.of(Dto.richiesta(3L)));
        mvc.perform(get("/admin/richieste")).andExpect(status().isOk())
                .andExpect(view().name("moderazione/richieste"))
                .andExpect(model().attribute("numeroRichieste", 1))
                .andExpect(model().attribute("numeroSegnalazioni", 0));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void archivia() throws Exception {
        mvc.perform(post("/admin/segnalazioni/1/archivia").with(csrf()))
                .andExpect(redirectedUrl("/admin")).andExpect(flash().attribute("messaggio", "Segnalazione ignorata."));
        verify(moderazione).rimuoviSegnalazione(1L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void senzaCsrf() throws Exception {
        mvc.perform(post("/admin/segnalazioni/1/archivia")).andExpect(status().isForbidden());
        verifyNoInteractions(moderazione);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void rimuoviRecensione() throws Exception {
        mvc.perform(post("/admin/recensioni/7/rimuovi").with(csrf())).andExpect(redirectedUrl("/admin"));
        verify(moderazione).rimuoviRecensione(7L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void rimuoviCommento() throws Exception {
        mvc.perform(post("/admin/commenti/9/rimuovi").with(csrf())).andExpect(redirectedUrl("/admin"));
        verify(moderazione).rimuoviCommento(9L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void rimuoviUtente() throws Exception {
        mvc.perform(post("/admin/utenti/sara.conti/rimuovi").with(csrf())).andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("messaggio", "Utente sara.conti rimosso con tutti i suoi contenuti."));
        verify(moderazione).rimuoviUtente("sara.conti");
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void rimuoviAdmin() throws Exception {
        doThrow(new OperazioneNonConsentitaException("No")).when(moderazione).rimuoviUtente("admin");
        mvc.perform(post("/admin/utenti/admin/rimuovi").with(csrf())).andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("messaggio", "No"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void approva() throws Exception {
        mvc.perform(post("/admin/richieste/3/approva").with(csrf())).andExpect(redirectedUrl("/admin/richieste"))
                .andExpect(flash().attribute("messaggio", "Richiesta approvata: l'utente ora e' verificato."));
        verify(moderazione).approvaVerifica(3L);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void approvaNonValida() throws Exception {
        doThrow(new OperazioneNonConsentitaException("Gia' gestita")).when(moderazione).approvaVerifica(3L);
        mvc.perform(post("/admin/richieste/3/approva").with(csrf()))
                .andExpect(flash().attribute("messaggio", "Gia' gestita"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void rifiuta() throws Exception {
        mvc.perform(post("/admin/richieste/3/rifiuta").with(csrf())).andExpect(redirectedUrl("/admin/richieste"));
        verify(moderazione).rifiutaVerifica(3L);
    }
}
