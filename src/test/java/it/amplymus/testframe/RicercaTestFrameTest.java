package it.amplymus.testframe;

import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.exception.ServizioEsternoNonDisponibileException;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;
import it.amplymus.testutil.Dto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TC_1 (ricerca): un caso per ogni test frame del Test Plan.
 * Il percorso e' completo (controller, service, database H2); solo il catalogo esterno e' simulato.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RicercaTestFrameTest {

    /** Esito atteso del test frame. */
    enum Esito { TUTTE_LE_SEZIONI, ALCUNE_SEZIONI, PROFILI_UTENTE, CAMPO_VUOTO, TROPPO_LUNGA, SERVIZIO_GIU }

    @Autowired MockMvc mvc;
    @Autowired AccountService account;
    @MockitoBean IntegrazioneAPIService catalogoEsterno;

    @BeforeEach
    void prepara() {
        RegistrazioneForm f = new RegistrazioneForm();
        f.setUsername("giulia.rossi");
        f.setEmail("giulia.rossi@gmail.com");
        f.setPassword("Segreta!2026");
        f.setConfermaPassword("Segreta!2026");
        account.registra(f);
    }

    /** Test frame: id, testo cercato, filtro, servizio disponibile, esito atteso. */
    static Stream<Arguments> frame() {
        return Stream.of(
                Arguments.of("TC_1.TF_1", "daft punk", "musica", true, Esito.TUTTE_LE_SEZIONI),
                Arguments.of("TC_1.TF_2", "get lucky", "musica", true, Esito.ALCUNE_SEZIONI),
                Arguments.of("TC_1.TF_3", "d", "musica", true, Esito.TUTTE_LE_SEZIONI),
                Arguments.of("TC_1.TF_4", "d".repeat(100), "musica", true, Esito.TUTTE_LE_SEZIONI),
                Arguments.of("TC_1.TF_5", "giulia", "utenti", true, Esito.PROFILI_UTENTE),
                Arguments.of("TC_1.TF_6", "", "musica", true, Esito.CAMPO_VUOTO),
                Arguments.of("TC_1.TF_7", "     ", "musica", true, Esito.CAMPO_VUOTO),
                Arguments.of("TC_1.TF_8", "d".repeat(101), "musica", true, Esito.TROPPO_LUNGA),
                Arguments.of("TC_1.TF_9", "daft punk", "musica", false, Esito.SERVIZIO_GIU));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("frame")
    @SuppressWarnings("unchecked")
    void ricerca(String tf, String q, String tipo, boolean servizioOk, Esito esito) throws Exception {
        if (!servizioOk) {
            when(catalogoEsterno.cercaContenuti(anyString()))
                    .thenThrow(new ServizioEsternoNonDisponibileException("Servizio non disponibile", null));
        } else if (esito == Esito.ALCUNE_SEZIONI) {
            when(catalogoEsterno.cercaContenuti(anyString()))
                    .thenReturn(new RisultatiRicercaDto(List.of(), List.of(), List.of(Dto.brano())));
        } else {
            when(catalogoEsterno.cercaContenuti(anyString())).thenReturn(
                    new RisultatiRicercaDto(List.of(Dto.artista()), List.of(Dto.album()), List.of(Dto.brano())));
        }

        ResultActions r = mvc.perform(get("/ricerca").param("q", q).param("tipo", tipo));

        switch (esito) {
            case TUTTE_LE_SEZIONI -> assertSezioni(r, 1, 1, 1);
            case ALCUNE_SEZIONI -> assertSezioni(r, 0, 0, 1);
            case PROFILI_UTENTE -> {
                r.andExpect(status().isOk());
                List<UtenteDto> utenti = (List<UtenteDto>) r.andReturn().getModelAndView().getModel().get("utenti");
                assertEquals(List.of("giulia.rossi"), utenti.stream().map(UtenteDto::username).toList());
            }
            case CAMPO_VUOTO -> r.andExpect(status().isOk())
                    .andExpect(model().attribute("ricercaVuota", true))
                    .andExpect(model().attributeDoesNotExist("risultati", "utenti"));
            case TROPPO_LUNGA -> r.andExpect(status().isOk())
                    .andExpect(model().attribute("ricercaTroppoLunga", true))
                    .andExpect(model().attributeDoesNotExist("risultati", "utenti"));
            case SERVIZIO_GIU -> r.andExpect(status().isServiceUnavailable()).andExpect(view().name("error/503"));
        }

        if (esito == Esito.CAMPO_VUOTO || esito == Esito.TROPPO_LUNGA || esito == Esito.PROFILI_UTENTE) {
            verify(catalogoEsterno, never()).cercaContenuti(anyString());
        } else {
            verify(catalogoEsterno).cercaContenuti(q.strip());
        }
    }

    private static void assertSezioni(ResultActions r, int artisti, int album, int brani) throws Exception {
        r.andExpect(status().isOk());
        RisultatiRicercaDto ris = (RisultatiRicercaDto) r.andReturn().getModelAndView().getModel().get("risultati");
        assertEquals(artisti, ris.artisti().size());
        assertEquals(album, ris.album().size());
        assertEquals(brani, ris.brani().size());
    }
}
