package it.amplymus.recensioni.controller;

import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.service.RecensioniService;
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

@WebMvcTest(RecensioniController.class)
@Import(SecurityConfig.class)
class RecensioniControllerTest {

    private static final String ALBUM = "6575789";

    @Autowired MockMvc mvc;
    @MockitoBean RecensioniService recensioni;
    @MockitoBean CatalogoService catalogo;

    // ---------------------------------------------------------------- scrittura

    @Test
    void nuovaOspite() throws Exception {
        mvc.perform(get("/album/" + ALBUM + "/recensione")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(recensioni);
    }

    @Test
    @WithMockUser("luca.moretti")
    void nuova() throws Exception {
        when(recensioni.idRecensioneDi("luca.moretti", TipoContenuto.ALBUM, ALBUM)).thenReturn(null);
        when(catalogo.descriviContenuto(TipoContenuto.ALBUM, ALBUM)).thenReturn(Dto.contenuto());
        mvc.perform(get("/album/" + ALBUM + "/recensione")).andExpect(status().isOk())
                .andExpect(view().name("recensioni/scrivi"))
                .andExpect(model().attribute("azioneRecensione", "/album/" + ALBUM + "/recensione"))
                .andExpect(model().attributeExists("recensioneForm"));
    }

    @Test
    @WithMockUser("luca.moretti")
    void nuovaGiaScritta() throws Exception {
        when(recensioni.idRecensioneDi("luca.moretti", TipoContenuto.ALBUM, ALBUM)).thenReturn(5L);
        mvc.perform(get("/album/" + ALBUM + "/recensione")).andExpect(redirectedUrl("/recensione/5/modifica"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void nuovaAdmin() throws Exception {
        mvc.perform(get("/brano/1/recensione")).andExpect(redirectedUrl("/brano/1"));
        verifyNoInteractions(recensioni);
    }

    @Test
    @WithMockUser("luca.moretti")
    void tipoNonValido() throws Exception {
        mvc.perform(get("/playlist/1/recensione")).andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser("luca.moretti")
    void scriviOk() throws Exception {
        when(recensioni.scriviRecensione(eq("luca.moretti"), eq(TipoContenuto.ALBUM), eq(ALBUM), any(RecensioneForm.class)))
                .thenReturn(8L);
        mvc.perform(post("/album/" + ALBUM + "/recensione").with(csrf())
                        .param("titolo", "Capolavoro").param("testo", "Bellissimo").param("valutazione", "5"))
                .andExpect(redirectedUrl("/recensione/8"))
                .andExpect(flash().attribute("messaggio", "Recensione pubblicata."));
    }

    @Test
    @WithMockUser("luca.moretti")
    void scriviNonValida() throws Exception {
        when(catalogo.descriviContenuto(TipoContenuto.ALBUM, ALBUM)).thenReturn(Dto.contenuto());
        mvc.perform(post("/album/" + ALBUM + "/recensione").with(csrf()).param("valutazione", "6"))
                .andExpect(status().isOk()).andExpect(view().name("recensioni/scrivi"))
                .andExpect(model().attributeHasFieldErrors("recensioneForm", "titolo", "testo", "valutazione"));
        verify(recensioni, never()).scriviRecensione(any(), any(), any(), any());
    }

    @Test
    @WithMockUser("luca.moretti")
    void scriviRifiutata() throws Exception {
        when(recensioni.scriviRecensione(any(), any(), any(), any()))
                .thenThrow(new OperazioneNonConsentitaException("Hai gia' recensito"));
        mvc.perform(post("/album/" + ALBUM + "/recensione").with(csrf())
                        .param("titolo", "T").param("testo", "T").param("valutazione", "3"))
                .andExpect(redirectedUrl("/album/" + ALBUM))
                .andExpect(flash().attribute("messaggio", "Hai gia' recensito"));
    }

    // ---------------------------------------------------------------- dettaglio

    @Test
    void dettaglioOspite() throws Exception {
        when(recensioni.trovaPerId(7L, null)).thenReturn(Dto.recensione(7L, "giulia.rossi"));
        when(recensioni.consultaCommenti(7L)).thenReturn(List.of(Dto.commento(1L, "marco_bianchi")));
        mvc.perform(get("/recensione/7")).andExpect(status().isOk()).andExpect(view().name("recensioni/dettaglio"))
                .andExpect(model().attribute("commenti", hasSize(1)))
                .andExpect(model().attributeExists("commentoForm", "segnalazioneForm"));
    }

    @Test
    @WithMockUser("giulia.rossi")
    void dettaglioAutore() throws Exception {
        when(recensioni.trovaPerId(7L, "giulia.rossi")).thenReturn(Dto.recensione(7L, "giulia.rossi"));
        mvc.perform(get("/recensione/7")).andExpect(status().isOk());
    }

    @Test
    void dettaglioInesistente() throws Exception {
        when(recensioni.trovaPerId(99L, null)).thenThrow(new RisorsaNonTrovataException("Recensione non trovata"));
        mvc.perform(get("/recensione/99")).andExpect(status().isNotFound()).andExpect(view().name("error/404"));
    }

    // ---------------------------------------------------------------- modifica ed eliminazione

    @Test
    @WithMockUser("giulia.rossi")
    void modifica() throws Exception {
        when(recensioni.trovaPerId(7L, "giulia.rossi")).thenReturn(Dto.recensione(7L, "giulia.rossi"));
        mvc.perform(get("/recensione/7/modifica")).andExpect(status().isOk())
                .andExpect(view().name("recensioni/modifica"))
                .andExpect(model().attribute("recensioneForm", hasProperty("titolo", is("Titolo 7"))))
                .andExpect(model().attribute("recensioneForm", hasProperty("valutazione", is(4))));
    }

    @Test
    @WithMockUser("luca.moretti")
    void modificaAltrui() throws Exception {
        when(recensioni.trovaPerId(7L, "luca.moretti")).thenReturn(Dto.recensione(7L, "giulia.rossi"));
        mvc.perform(get("/recensione/7/modifica")).andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @WithMockUser("giulia.rossi")
    void salvaModifica() throws Exception {
        mvc.perform(post("/recensione/7/modifica").with(csrf())
                        .param("titolo", "Nuovo").param("testo", "Testo").param("valutazione", "2"))
                .andExpect(redirectedUrl("/recensione/7"))
                .andExpect(flash().attribute("messaggio", "Recensione aggiornata."));
        verify(recensioni).modificaRecensione(eq("giulia.rossi"), eq(7L), any(RecensioneForm.class));
    }

    @Test
    @WithMockUser("giulia.rossi")
    void salvaNonValida() throws Exception {
        when(recensioni.trovaPerId(7L, "giulia.rossi")).thenReturn(Dto.recensione(7L, "giulia.rossi"));
        mvc.perform(post("/recensione/7/modifica").with(csrf()).param("titolo", "").param("testo", "x").param("valutazione", "3"))
                .andExpect(status().isOk()).andExpect(view().name("recensioni/modifica"))
                .andExpect(model().attributeHasFieldErrors("recensioneForm", "titolo"));
        verify(recensioni, never()).modificaRecensione(any(), any(), any());
    }

    @Test
    @WithMockUser("giulia.rossi")
    void elimina() throws Exception {
        mvc.perform(post("/recensione/7/elimina").with(csrf())).andExpect(redirectedUrl("/profilo"))
                .andExpect(flash().attribute("messaggio", "Recensione eliminata."));
        verify(recensioni).eliminaRecensione("giulia.rossi", 7L);
    }

    @Test
    @WithMockUser("luca.moretti")
    void eliminaAltrui() throws Exception {
        doThrow(new OperazioneNonConsentitaException("No")).when(recensioni).eliminaRecensione("luca.moretti", 7L);
        mvc.perform(post("/recensione/7/elimina").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void eliminaOspite() throws Exception {
        mvc.perform(post("/recensione/7/elimina").with(csrf())).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(recensioni);
    }

    @Test
    void dettaglioConErrori() throws Exception {
        when(recensioni.trovaPerId(7L, null)).thenReturn(Dto.recensione(7L, "giulia.rossi"));
        it.amplymus.social.dto.CommentoForm c = new it.amplymus.social.dto.CommentoForm();
        c.setTesto("bozza");
        mvc.perform(get("/recensione/7").flashAttr("commentoForm", c)
                        .flashAttr("segnalazioneForm", new it.amplymus.social.dto.SegnalazioneForm()))
                .andExpect(status().isOk()).andExpect(model().attribute("commentoForm", c));
    }

    @Test
    @WithMockUser("giulia.rossi")
    void modificaConBozza() throws Exception {
        when(recensioni.trovaPerId(7L, "giulia.rossi")).thenReturn(Dto.recensione(7L, "giulia.rossi"));
        RecensioneForm bozza = new RecensioneForm();
        bozza.setTitolo("Bozza");
        bozza.setTesto("Testo");
        bozza.setValutazione(2);
        mvc.perform(get("/recensione/7/modifica").flashAttr("recensioneForm", bozza))
                .andExpect(status().isOk()).andExpect(model().attribute("recensioneForm", bozza));
    }
}
