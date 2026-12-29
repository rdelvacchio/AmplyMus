package it.amplymus.catalogo.controller;

import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.common.exception.ServizioEsternoNonDisponibileException;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.service.RecensioniService;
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

@WebMvcTest(CatalogoController.class)
@Import(SecurityConfig.class)
class CatalogoControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean CatalogoService catalogo;
    @MockitoBean RecensioniService recensioni;
    @MockitoBean VerificatoService verificato;

    // ---------------------------------------------------------------- ricerca

    @Test
    void primaVisita() throws Exception {
        mvc.perform(get("/ricerca")).andExpect(status().isOk()).andExpect(view().name("catalogo/ricerca"))
                .andExpect(model().attribute("ricercaVuota", false))
                .andExpect(model().attribute("tipoRicerca", "musica"));
        verifyNoInteractions(catalogo);
    }

    @Test
    void ricercaVuota() throws Exception {
        mvc.perform(get("/ricerca").param("q", "   ")).andExpect(model().attribute("ricercaVuota", true));
        verifyNoInteractions(catalogo);
    }

    @Test
    void troppoLunga() throws Exception {
        mvc.perform(get("/ricerca").param("q", "x".repeat(101))).andExpect(model().attribute("ricercaTroppoLunga", true));
        verifyNoInteractions(catalogo);
    }

    @Test
    void ricercaMusica() throws Exception {
        when(catalogo.ricercaContenuti("daft punk")).thenReturn(
                new RisultatiRicercaDto(List.of(Dto.artista()), List.of(Dto.album()), List.of(Dto.brano())));
        mvc.perform(get("/ricerca").param("q", " daft punk ")).andExpect(status().isOk())
                .andExpect(model().attribute("q", "daft punk"))
                .andExpect(model().attributeExists("risultati"));
        verify(catalogo, never()).ricercaUtenti(anyString());
    }

    @Test
    void ricercaSenzaRisultati() throws Exception {
        when(catalogo.ricercaContenuti("zzz")).thenReturn(new RisultatiRicercaDto(List.of(), List.of(), List.of()));
        mvc.perform(get("/ricerca").param("q", "zzz")).andExpect(status().isOk());
    }

    @Test
    void ricercaUtenti() throws Exception {
        when(catalogo.ricercaUtenti("giulia")).thenReturn(List.of(Dto.utente("giulia.rossi", true)));
        mvc.perform(get("/ricerca").param("q", "giulia").param("tipo", "utenti")).andExpect(status().isOk())
                .andExpect(model().attribute("tipoRicerca", "utenti"))
                .andExpect(model().attribute("utenti", hasSize(1)));
        verify(catalogo, never()).ricercaContenuti(anyString());
    }

    @Test
    void tipoSconosciuto() throws Exception {
        when(catalogo.ricercaContenuti("a")).thenReturn(new RisultatiRicercaDto(List.of(), List.of(), List.of()));
        mvc.perform(get("/ricerca").param("q", "a").param("tipo", "altro"))
                .andExpect(model().attribute("tipoRicerca", "musica"));
    }

    @Test
    void deezerGiu() throws Exception {
        when(catalogo.ricercaContenuti("a")).thenThrow(new ServizioEsternoNonDisponibileException("giu", null));
        mvc.perform(get("/ricerca").param("q", "a")).andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error/503"));
    }

    // ---------------------------------------------------------------- schede

    @Test
    void artista() throws Exception {
        when(catalogo.consultaInfoArtista("27")).thenReturn(Dto.artista());
        mvc.perform(get("/artista/27")).andExpect(status().isOk()).andExpect(view().name("catalogo/artista"))
                .andExpect(model().attribute("tipo", "artista"))
                .andExpect(model().attribute("media", 0.0));
        verify(recensioni).consultaRecensioni(TipoContenuto.ARTISTA, "27", null);
    }

    @Test
    void artistaInesistente() throws Exception {
        when(catalogo.consultaInfoArtista("0")).thenThrow(new RisorsaNonTrovataException("Artista non trovato"));
        mvc.perform(get("/artista/0")).andExpect(status().isNotFound()).andExpect(view().name("error/404"));
    }

    @Test
    void albumRecenti() throws Exception {
        RecensioneDto vecchia = Dto.recensione(1L, "giulia.rossi", 5, 10, Dto.DATA.minusDays(3));
        RecensioneDto nuova = Dto.recensione(2L, "marco_bianchi", 2, 1, Dto.DATA);
        when(catalogo.consultaInfoAlbum("6575789")).thenReturn(Dto.album());
        when(recensioni.consultaRecensioni(TipoContenuto.ALBUM, "6575789", null)).thenReturn(List.of(vecchia, nuova));
        mvc.perform(get("/album/6575789")).andExpect(status().isOk()).andExpect(view().name("catalogo/album"))
                .andExpect(model().attribute("recensioni", contains(nuova, vecchia)))
                .andExpect(model().attribute("media", 3.5))
                .andExpect(model().attribute("ordina", "recenti"));
    }

    @Test
    void albumApprezzate() throws Exception {
        RecensioneDto popolare = Dto.recensione(1L, "giulia.rossi", 5, 10, Dto.DATA.minusDays(3));
        RecensioneDto nuova = Dto.recensione(2L, "marco_bianchi", 2, 1, Dto.DATA);
        when(catalogo.consultaInfoAlbum("6575789")).thenReturn(Dto.album());
        when(recensioni.consultaRecensioni(TipoContenuto.ALBUM, "6575789", null)).thenReturn(List.of(nuova, popolare));
        mvc.perform(get("/album/6575789").param("ordina", "apprezzate"))
                .andExpect(model().attribute("recensioni", contains(popolare, nuova)));
    }

    @Test
    @WithMockUser("luca.moretti")
    void albumConLogin() throws Exception {
        when(catalogo.consultaInfoAlbum("6575789")).thenReturn(Dto.album());
        when(recensioni.idRecensioneDi("luca.moretti", TipoContenuto.ALBUM, "6575789")).thenReturn(5L);
        mvc.perform(get("/album/6575789")).andExpect(status().isOk())
                .andExpect(model().attribute("miaRecensione", 5L))
                .andExpect(model().attribute("preferito", false));
        verify(recensioni).consultaRecensioni(TipoContenuto.ALBUM, "6575789", "luca.moretti");
    }

    @Test
    void branoOspite() throws Exception {
        when(catalogo.consultaInfoBrano("67238735")).thenReturn(Dto.brano());
        mvc.perform(get("/brano/67238735")).andExpect(status().isOk()).andExpect(view().name("catalogo/brano"))
                .andExpect(model().attributeDoesNotExist("miePlaylist"));
        verify(verificato, never()).consultaPlaylist(anyString());
    }

    @Test
    @WithMockUser("luca.moretti")
    void branoRegistrato() throws Exception {
        when(catalogo.consultaInfoBrano("67238735")).thenReturn(Dto.brano());
        mvc.perform(get("/brano/67238735")).andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("miePlaylist"));
    }

    @Test
    @WithMockUser(username = "giulia.rossi", roles = "VERIFICATO")
    void branoVerificato() throws Exception {
        when(catalogo.consultaInfoBrano("67238735")).thenReturn(Dto.brano());
        when(verificato.consultaPlaylist("giulia.rossi")).thenReturn(List.of(Dto.playlist(1L, "giulia.rossi")));
        when(verificato.isPreferito("giulia.rossi", TipoContenuto.BRANO, "67238735")).thenReturn(true);
        mvc.perform(get("/brano/67238735")).andExpect(status().isOk())
                .andExpect(model().attribute("miePlaylist", hasSize(1)))
                .andExpect(model().attribute("preferito", true));
    }
}
