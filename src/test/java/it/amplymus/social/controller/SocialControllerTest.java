package it.amplymus.social.controller;

import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.social.dto.ProfiloDto;
import it.amplymus.social.service.SocialService;
import it.amplymus.verificato.service.VerificatoService;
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

@WebMvcTest({SocialController.class, HomeController.class, ProfiloController.class})
@Import(SecurityConfig.class)
class SocialControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean SocialService social;
    @MockitoBean VerificatoService verificato;

    // ---------------------------------------------------------------- home

    @Test
    void homeOspite() throws Exception {
        when(social.consultaScopri(6, null)).thenReturn(List.of(Dto.recensione(1L, "giulia.rossi")));
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("home/home"))
                .andExpect(model().attribute("scopri", hasSize(1)))
                .andExpect(model().attributeDoesNotExist("seguiti"));
        verify(social, never()).consultaSeguiti(any(), anyInt());
    }

    @Test
    @WithMockUser("luca.moretti")
    void homeRegistrato() throws Exception {
        when(social.consultaSeguiti("luca.moretti", 0)).thenReturn(List.of(Dto.recensione(2L, "giulia.rossi")));
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(model().attribute("seguiti", hasSize(1)));
        verify(social).consultaScopri(6, "luca.moretti");
    }

    // ---------------------------------------------------------------- profilo

    @Test
    void mioProfiloOspite() throws Exception {
        mvc.perform(get("/profilo")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void mioProfilo() throws Exception {
        mvc.perform(get("/profilo")).andExpect(redirectedUrl("/profilo/luca.moretti"));
    }

    @Test
    void profiloNonVerificato() throws Exception {
        when(social.consultaProfilo("luca.moretti", null)).thenReturn(Dto.profilo("luca.moretti", false, false));
        mvc.perform(get("/profilo/luca.moretti")).andExpect(status().isOk()).andExpect(view().name("social/profilo"))
                .andExpect(model().attributeDoesNotExist("statistiche", "playlist", "preferiti"))
                .andExpect(model().attributeDoesNotExist("paginaAttiva"));
        verifyNoInteractions(verificato);
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void profiloVerificato() throws Exception {
        when(social.consultaProfilo("giulia.rossi", "giulia.rossi")).thenReturn(Dto.profilo("giulia.rossi", true, true));
        when(verificato.consultaStatistiche("giulia.rossi")).thenReturn(Dto.statistiche());
        when(verificato.consultaPlaylist("giulia.rossi")).thenReturn(List.of(Dto.playlist(1L, "giulia.rossi")));
        when(verificato.consultaPreferiti("giulia.rossi")).thenReturn(List.of(Dto.contenuto()));
        mvc.perform(get("/profilo/giulia.rossi")).andExpect(status().isOk())
                .andExpect(model().attribute("paginaAttiva", "profilo"))
                .andExpect(model().attributeExists("statistiche", "playlist", "preferiti"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void profiloAltrui() throws Exception {
        ProfiloDto p = Dto.profilo("giulia.rossi", false, false);
        when(social.consultaProfilo("giulia.rossi", "luca.moretti")).thenReturn(
                new ProfiloDto(p.utente(), List.of(), 0, 0, true, false));
        mvc.perform(get("/profilo/giulia.rossi")).andExpect(status().isOk());
    }

    @Test
    void profiloInesistente() throws Exception {
        when(social.consultaProfilo("nessuno", null)).thenThrow(new RisorsaNonTrovataException("Utente non trovato"));
        mvc.perform(get("/profilo/nessuno")).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- like

    @Test
    @WithMockUser("luca.moretti")
    void like() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf())).andExpect(redirectedUrl("/recensione/7"));
        verify(social).aggiungiLike("luca.moretti", 7L);
    }

    @Test
    @WithMockUser("luca.moretti")
    void likeTornaIndietro() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf()).header("Referer", "http://localhost/album/1?ordina=apprezzate"))
                .andExpect(redirectedUrl("/album/1?ordina=apprezzate"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void likeRefererSenzaQuery() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf()).header("Referer", "http://localhost/profilo/giulia.rossi"))
                .andExpect(redirectedUrl("/profilo/giulia.rossi"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void likeRefererEsterno() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf()).header("Referer", "http://localhost//sito-esterno.com/x"))
                .andExpect(redirectedUrl("/recensione/7"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void likeRefererSenzaPercorso() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf()).header("Referer", "mailto:a@b.it"))
                .andExpect(redirectedUrl("/recensione/7"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void likeRefererNonValido() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf()).header("Referer", "http://a b"))
                .andExpect(redirectedUrl("/recensione/7"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void unlike() throws Exception {
        mvc.perform(post("/recensione/7/unlike").with(csrf())).andExpect(redirectedUrl("/recensione/7"));
        verify(social).rimuoviLike("luca.moretti", 7L);
    }

    @Test
    void likeOspite() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf())).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(social);
    }

    // ---------------------------------------------------------------- commenti

    @Test
    @WithMockUser("luca.moretti")
    void commenta() throws Exception {
        mvc.perform(post("/recensione/7/commento").with(csrf()).param("testo", "Bella"))
                .andExpect(redirectedUrl("/recensione/7#commenti"));
        verify(social).scriviCommento(eq("luca.moretti"), eq(7L), any());
    }

    @Test
    @WithMockUser("luca.moretti")
    void commentoVuoto() throws Exception {
        mvc.perform(post("/recensione/7/commento").with(csrf()).param("testo", ""))
                .andExpect(redirectedUrl("/recensione/7#commenti"))
                .andExpect(flash().attributeExists("commentoForm",
                        "org.springframework.validation.BindingResult.commentoForm"));
        verifyNoInteractions(social);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void commentoRifiutato() throws Exception {
        when(social.scriviCommento(any(), any(), any())).thenThrow(new OperazioneNonConsentitaException("No"));
        mvc.perform(post("/recensione/7/commento").with(csrf()).param("testo", "Ciao"))
                .andExpect(flash().attribute("messaggio", "No"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void eliminaCommento() throws Exception {
        when(social.eliminaCommento("luca.moretti", 3L)).thenReturn(7L);
        mvc.perform(post("/commento/3/elimina").with(csrf())).andExpect(redirectedUrl("/recensione/7#commenti"))
                .andExpect(flash().attribute("messaggio", "Commento eliminato."));
    }

    // ---------------------------------------------------------------- segnalazioni

    @Test
    @WithMockUser("luca.moretti")
    void segnalaRecensione() throws Exception {
        mvc.perform(post("/recensione/7/segnala").with(csrf()).param("motivo", "Spam"))
                .andExpect(redirectedUrl("/recensione/7"))
                .andExpect(flash().attribute("messaggio", "Segnalazione inviata, grazie: la controlleremo al piu' presto."));
        verify(social).segnalaRecensione(eq("luca.moretti"), eq(7L), any());
    }

    @Test
    @WithMockUser("luca.moretti")
    void segnalaSenzaMotivo() throws Exception {
        mvc.perform(post("/recensione/7/segnala").with(csrf()).param("motivo", ""))
                .andExpect(redirectedUrl("/recensione/7#segnala"))
                .andExpect(flash().attribute("messaggio", "Scrivi il motivo della segnalazione."));
        verifyNoInteractions(social);
    }

    @Test
    @WithMockUser("giulia.rossi")
    void segnalaPropria() throws Exception {
        doThrow(new OperazioneNonConsentitaException("Non puoi")).when(social).segnalaRecensione(any(), any(), any());
        mvc.perform(post("/recensione/7/segnala").with(csrf()).param("motivo", "Spam"))
                .andExpect(flash().attribute("messaggio", "Non puoi"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void segnalaCommento() throws Exception {
        when(social.segnalaCommento(eq("luca.moretti"), eq(3L), any())).thenReturn(7L);
        mvc.perform(post("/commento/3/segnala").with(csrf()).param("motivo", "Offese"))
                .andExpect(redirectedUrl("/recensione/7#commenti"));
        verify(social).segnalaCommento(eq("luca.moretti"), eq(3L), argThat(f -> f.getMotivo().equals("Offese")));
    }

    @Test
    @WithMockUser("luca.moretti")
    void segnalaCommentoRapido() throws Exception {
        when(social.segnalaCommento(any(), any(), any())).thenReturn(7L);
        mvc.perform(post("/commento/3/segnala").with(csrf())).andExpect(redirectedUrl("/recensione/7#commenti"));
        verify(social).segnalaCommento(eq("luca.moretti"), eq(3L),
                argThat(f -> f.getMotivo().equals("Contenuto inappropriato")));
    }

    // ---------------------------------------------------------------- follow

    @Test
    @WithMockUser("luca.moretti")
    void segui() throws Exception {
        mvc.perform(post("/profilo/giulia.rossi/segui").with(csrf())).andExpect(redirectedUrl("/profilo/giulia.rossi"));
        verify(social).follow("luca.moretti", "giulia.rossi");
    }

    @Test
    @WithMockUser("luca.moretti")
    void seguiSeStesso() throws Exception {
        doThrow(new OperazioneNonConsentitaException("No")).when(social).follow("luca.moretti", "luca.moretti");
        mvc.perform(post("/profilo/luca.moretti/segui").with(csrf())).andExpect(flash().attribute("messaggio", "No"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void smetti() throws Exception {
        mvc.perform(post("/profilo/giulia.rossi/smetti").with(csrf())).andExpect(redirectedUrl("/profilo/giulia.rossi"));
        verify(social).unfollow("luca.moretti", "giulia.rossi");
    }

    @Test
    @WithMockUser("luca.moretti")
    void likeRefererRelativo() throws Exception {
        mvc.perform(post("/recensione/7/like").with(csrf()).header("Referer", "album/1"))
                .andExpect(redirectedUrl("/recensione/7"));
    }
}
