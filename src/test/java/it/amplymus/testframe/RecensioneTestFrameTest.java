package it.amplymus.testframe;

import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.recensioni.dao.RecensioneDAO;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.testutil.Dto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TC_2 (scrittura di una recensione): un caso per ogni test frame del Test Plan.
 * Percorso completo fino al database H2; il catalogo esterno e' simulato.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RecensioneTestFrameTest {

    enum Esito { PUBBLICATA, PUBBLICATA_BADGE, CAMPO_ERRATO, GIA_RECENSITO, ERRORE_DB }

    private static final String ALBUM = "6575789";
    private static final String UTENTE = "luca.moretti";

    @Autowired MockMvc mvc;
    @Autowired AccountService account;
    @Autowired RecensioniService recensioni;
    @MockitoSpyBean RecensioneDAO recensioneDAO;
    @MockitoBean IntegrazioneAPIService catalogoEsterno;

    @BeforeEach
    void prepara() {
        when(catalogoEsterno.recuperaInfoAlbum(anyString())).thenReturn(Dto.album());
        RegistrazioneForm f = new RegistrazioneForm();
        f.setUsername(UTENTE);
        f.setEmail(UTENTE + "@gmail.com");
        f.setPassword("Segreta!2026");
        f.setConfermaPassword("Segreta!2026");
        account.registra(f);
    }

    private static final String T = "Capolavoro";                // titolo valido (2..99)
    private static final String X = "Un album che non stanca mai."; // testo valido (2..1999)

    /** id, titolo, testo, voto (0 = non selezionato), gia' recensito, verificato, salvataggio ok, esito, campo errato. */
    static Stream<Arguments> frame() {
        return Stream.of(
                Arguments.of("TC_2.TF_1", T, X, 4, false, false, true, Esito.PUBBLICATA, null),
                Arguments.of("TC_2.TF_2", "A", X, 4, false, false, true, Esito.PUBBLICATA, null),
                Arguments.of("TC_2.TF_3", "A".repeat(100), X, 4, false, false, true, Esito.PUBBLICATA, null),
                Arguments.of("TC_2.TF_4", T, "B", 4, false, false, true, Esito.PUBBLICATA, null),
                Arguments.of("TC_2.TF_5", T, "B".repeat(2000), 4, false, false, true, Esito.PUBBLICATA, null),
                Arguments.of("TC_2.TF_6", T, X, 5, false, true, true, Esito.PUBBLICATA_BADGE, null),
                Arguments.of("TC_2.TF_7", "", X, 4, false, false, true, Esito.CAMPO_ERRATO, "titolo"),
                Arguments.of("TC_2.TF_8", "    ", X, 4, false, false, true, Esito.CAMPO_ERRATO, "titolo"),
                Arguments.of("TC_2.TF_9", "A".repeat(101), X, 4, false, false, true, Esito.CAMPO_ERRATO, "titolo"),
                Arguments.of("TC_2.TF_10", T, "", 4, false, false, true, Esito.CAMPO_ERRATO, "testo"),
                Arguments.of("TC_2.TF_11", T, "    ", 4, false, false, true, Esito.CAMPO_ERRATO, "testo"),
                Arguments.of("TC_2.TF_12", T, "B".repeat(2001), 4, false, false, true, Esito.CAMPO_ERRATO, "testo"),
                Arguments.of("TC_2.TF_13", T, X, 0, false, false, true, Esito.CAMPO_ERRATO, "valutazione"),
                Arguments.of("TC_2.TF_14", T, X, 4, true, false, true, Esito.GIA_RECENSITO, null),
                Arguments.of("TC_2.TF_15", T, X, 4, false, false, false, Esito.ERRORE_DB, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("frame")
    void scrivi(String tf, String titolo, String testo, int voto, boolean giaRecensito, boolean verificato,
                boolean salvataggioOk, Esito esito, String campo) throws Exception {
        if (verificato) {
            UtenteDto u = account.trovaPerUsername(UTENTE);
            account.impostaVerificato(u.id(), true);
        }
        Long precedente = giaRecensito ? recensioni.scriviRecensione(UTENTE, TipoContenuto.ALBUM, ALBUM, form()) : null;
        if (!salvataggioOk) {
            doThrow(new DataAccessResourceFailureException("Database non raggiungibile")).when(recensioneDAO).save(any());
        }

        MockHttpServletRequestBuilder richiesta = post("/album/" + ALBUM + "/recensione")
                .with(user(UTENTE).roles(verificato ? "VERIFICATO" : "REGISTRATO")).with(csrf())
                .param("titolo", titolo).param("testo", testo);
        if (voto > 0) richiesta.param("valutazione", String.valueOf(voto));

        switch (esito) {
            case PUBBLICATA, PUBBLICATA_BADGE -> {
                MvcResult r = mvc.perform(richiesta).andExpect(status().is3xxRedirection())
                        .andExpect(flash().attribute("messaggio", "Recensione pubblicata.")).andReturn();
                Long id = Long.valueOf(r.getResponse().getRedirectedUrl().replace("/recensione/", ""));
                RecensioneDto salvata = recensioni.trovaPerId(id, null);
                assertEquals(titolo.strip(), salvata.titolo());
                assertEquals(testo.strip(), salvata.testo());
                assertEquals(voto, salvata.valutazione());
                assertEquals(esito == Esito.PUBBLICATA_BADGE, salvata.autoreVerificato());
            }
            case CAMPO_ERRATO -> {
                mvc.perform(richiesta).andExpect(status().isOk()).andExpect(view().name("recensioni/scrivi"))
                        .andExpect(model().attributeHasFieldErrors("recensioneForm", campo));
                assertNull(recensioni.idRecensioneDi(UTENTE, TipoContenuto.ALBUM, ALBUM));
            }
            case GIA_RECENSITO -> {
                mvc.perform(richiesta).andExpect(redirectedUrl("/album/" + ALBUM))
                        .andExpect(flash().attributeExists("messaggio"));
                assertEquals(precedente, recensioni.idRecensioneDi(UTENTE, TipoContenuto.ALBUM, ALBUM));
                assertEquals(1, recensioni.contaRecensioni(UTENTE));
            }
            case ERRORE_DB -> {
                Exception e = assertThrows(Exception.class, () -> mvc.perform(richiesta));
                assertInstanceOf(DataAccessException.class, e.getCause());
            }
        }
    }

    private static RecensioneForm form() {
        RecensioneForm f = new RecensioneForm();
        f.setTitolo("Prima recensione");
        f.setTesto("Gia' scritta in precedenza.");
        f.setValutazione(3);
        return f;
    }
}
