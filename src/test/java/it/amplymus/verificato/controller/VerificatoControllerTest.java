package it.amplymus.verificato.controller;

import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.verificato.dto.PlaylistForm;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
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

@WebMvcTest(VerificatoController.class)
@Import(SecurityConfig.class)
class VerificatoControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean VerificatoService verificato;

    // ---------------------------------------------------------------- richiesta di verifica

    @Test
    void verificaOspite() throws Exception {
        mvc.perform(get("/verifica")).andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void paginaVerifica() throws Exception {
        when(verificato.haRichiestaInAttesa("luca.moretti")).thenReturn(true);
        mvc.perform(get("/verifica")).andExpect(status().isOk()).andExpect(view().name("verificato/richiesta"))
                .andExpect(model().attribute("richiestaInAttesa", true))
                .andExpect(model().attribute("giaVerificato", false));
    }

    @Test
    @WithMockUser("luca.moretti")
    void inviaRichiesta() throws Exception {
        mvc.perform(post("/verifica").with(csrf()).param("motivazione", "Scrivo per una rivista"))
                .andExpect(redirectedUrl("/profilo"))
                .andExpect(flash().attribute("messaggio", "Richiesta inviata: ti avviseremo quando sara' valutata."));
        verify(verificato).inviaRichiestaVerifica(eq("luca.moretti"), any(RichiestaVerificaForm.class));
    }

    @Test
    @WithMockUser("luca.moretti")
    void richiestaVuota() throws Exception {
        mvc.perform(post("/verifica").with(csrf()).param("motivazione", ""))
                .andExpect(status().isOk()).andExpect(view().name("verificato/richiesta"))
                .andExpect(model().attributeHasFieldErrors("richiestaVerificaForm", "motivazione"));
        verifyNoInteractions(verificato);
    }

    @Test
    @WithMockUser("luca.moretti")
    void richiestaDoppia() throws Exception {
        doThrow(new OperazioneNonConsentitaException("Gia' inviata")).when(verificato).inviaRichiestaVerifica(any(), any());
        mvc.perform(post("/verifica").with(csrf()).param("motivazione", "Ancora"))
                .andExpect(redirectedUrl("/profilo")).andExpect(flash().attribute("messaggio", "Gia' inviata"));
    }

    // ---------------------------------------------------------------- playlist

    @Test
    void playlistPubblica() throws Exception {
        when(verificato.trovaPlaylist(1L)).thenReturn(Dto.playlist(1L, "giulia.rossi"));
        mvc.perform(get("/playlist/1")).andExpect(status().isOk()).andExpect(view().name("verificato/playlist"));
    }

    @Test
    void playlistInesistente() throws Exception {
        when(verificato.trovaPlaylist(9L)).thenThrow(new RisorsaNonTrovataException("Playlist non trovata"));
        mvc.perform(get("/playlist/9")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser("luca.moretti")
    void nuovaNonVerificato() throws Exception {
        mvc.perform(get("/playlist/nuova")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void nuova() throws Exception {
        mvc.perform(get("/playlist/nuova")).andExpect(status().isOk()).andExpect(view().name("verificato/playlist-form"))
                .andExpect(model().attribute("azionePlaylist", "/playlist/nuova"));
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void crea() throws Exception {
        when(verificato.creaPlaylist(eq("giulia.rossi"), any(PlaylistForm.class))).thenReturn(4L);
        mvc.perform(post("/playlist/nuova").with(csrf()).param("titolo", "Estate"))
                .andExpect(redirectedUrl("/playlist/4"));
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void creaSenzaTitolo() throws Exception {
        mvc.perform(post("/playlist/nuova").with(csrf()).param("titolo", ""))
                .andExpect(status().isOk()).andExpect(view().name("verificato/playlist-form"))
                .andExpect(model().attributeHasFieldErrors("playlistForm", "titolo"));
        verifyNoInteractions(verificato);
    }

    @Test
    @WithMockUser("luca.moretti")
    void creaNonVerificato() throws Exception {
        mvc.perform(post("/playlist/nuova").with(csrf()).param("titolo", "Estate")).andExpect(status().isForbidden());
        verifyNoInteractions(verificato);
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void rinomina() throws Exception {
        when(verificato.trovaPlaylist(1L)).thenReturn(Dto.playlist(1L, "giulia.rossi"));
        mvc.perform(get("/playlist/1/rinomina")).andExpect(status().isOk())
                .andExpect(model().attribute("playlistForm", hasProperty("titolo", is("Estate"))))
                .andExpect(model().attribute("idPlaylist", 1L));
    }

    @Test
    @WithMockUser(username = "marco_bianchi", roles = "VERIFICATO")
    void rinominaAltrui() throws Exception {
        when(verificato.trovaPlaylist(1L)).thenReturn(Dto.playlist(1L, "giulia.rossi"));
        mvc.perform(get("/playlist/1/rinomina")).andExpect(status().isForbidden()).andExpect(view().name("error/403"));
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void salvaNome() throws Exception {
        mvc.perform(post("/playlist/1/rinomina").with(csrf()).param("titolo", "Inverno"))
                .andExpect(redirectedUrl("/playlist/1")).andExpect(flash().attribute("messaggio", "Playlist rinominata."));
        verify(verificato).rinominaPlaylist(eq("giulia.rossi"), eq(1L), any(PlaylistForm.class));
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void salvaNomeVuoto() throws Exception {
        mvc.perform(post("/playlist/1/rinomina").with(csrf()).param("titolo", " "))
                .andExpect(status().isOk()).andExpect(model().attribute("idPlaylist", 1L));
        verifyNoInteractions(verificato);
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void elimina() throws Exception {
        mvc.perform(post("/playlist/1/elimina").with(csrf())).andExpect(redirectedUrl("/profilo#playlist"));
        verify(verificato).eliminaPlaylist("giulia.rossi", 1L);
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void aggiungiBrano() throws Exception {
        mvc.perform(post("/playlist/1/aggiungi/67238735").with(csrf())).andExpect(redirectedUrl("/brano/67238735"))
                .andExpect(flash().attribute("messaggio", "Brano aggiunto alla playlist."));
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void branoGiaPresente() throws Exception {
        doThrow(new OperazioneNonConsentitaException("Gia' presente")).when(verificato).aggiungiBrano("giulia.rossi", 1L, "67238735");
        mvc.perform(post("/playlist/1/aggiungi/67238735").with(csrf()))
                .andExpect(flash().attribute("messaggio", "Gia' presente"));
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void rimuoviBrano() throws Exception {
        mvc.perform(post("/playlist/1/rimuovi/67238735").with(csrf())).andExpect(redirectedUrl("/playlist/1"));
        verify(verificato).rimuoviBrano("giulia.rossi", 1L, "67238735");
    }

    // ---------------------------------------------------------------- preferiti

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void aggiungiPreferito() throws Exception {
        mvc.perform(post("/preferiti/album/6575789").with(csrf())).andExpect(redirectedUrl("/album/6575789"))
                .andExpect(flash().attribute("messaggio", "Aggiunto ai preferiti."));
        verify(verificato).aggiungiPreferito("giulia.rossi", TipoContenuto.ALBUM, "6575789");
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void rimuoviPreferito() throws Exception {
        mvc.perform(post("/preferiti/artista/27/rimuovi").with(csrf())).andExpect(redirectedUrl("/artista/27"));
        verify(verificato).rimuoviPreferito("giulia.rossi", TipoContenuto.ARTISTA, "27");
    }

    @Test
    @WithMockUser("luca.moretti")
    void preferitoNonVerificato() throws Exception {
        mvc.perform(post("/preferiti/album/6575789").with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(verificato);
    }
}
