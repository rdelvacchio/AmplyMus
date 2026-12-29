package it.amplymus.testframe;

import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.service.AccountService;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.verificato.dao.RichiestaVerificaDAO;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
import it.amplymus.verificato.service.VerificatoService;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TC_3 (valutazione delle richieste di verifica): un caso per ogni test frame del Test Plan.
 * "Annulla" nella finestra di conferma non invia nulla al server: lo stato deve restare invariato.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VerificaTestFrameTest {

    enum Azione { APPROVA, RIFIUTA }
    enum Esito { APPROVATA, RIFIUTATA, INVARIATA, NESSUNA_RICHIESTA, ERRORE_DB }

    private static final String UTENTE = "luca.moretti";
    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");

    @Autowired MockMvc mvc;
    @Autowired AccountService account;
    @Autowired VerificatoService verificato;
    @MockitoSpyBean RichiestaVerificaDAO richiestaDAO;
    @MockitoBean IntegrazioneAPIService catalogoEsterno;

    /** id, richieste presenti, azione, conferma, salvataggio ok, esito. */
    static Stream<Arguments> frame() {
        return Stream.of(
                Arguments.of("TC_3.TF_1", true, Azione.APPROVA, true, true, Esito.APPROVATA),
                Arguments.of("TC_3.TF_2", true, Azione.RIFIUTA, true, true, Esito.RIFIUTATA),
                Arguments.of("TC_3.TF_3", true, Azione.APPROVA, false, true, Esito.INVARIATA),
                Arguments.of("TC_3.TF_4", true, Azione.RIFIUTA, false, true, Esito.INVARIATA),
                Arguments.of("TC_3.TF_5", false, null, false, true, Esito.NESSUNA_RICHIESTA),
                Arguments.of("TC_3.TF_6", true, Azione.APPROVA, true, false, Esito.ERRORE_DB));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("frame")
    void valuta(String tf, boolean presenti, Azione azione, boolean conferma, boolean salvataggioOk, Esito esito)
            throws Exception {
        registra(UTENTE);
        if (presenti) {
            RichiestaVerificaForm f = new RichiestaVerificaForm();
            f.setMotivazione("Scrivo recensioni per una rivista musicale.");
            verificato.inviaRichiestaVerifica(UTENTE, f);
        }
        if (!salvataggioOk) {
            doThrow(new DataAccessResourceFailureException("Database non raggiungibile")).when(richiestaDAO).delete(any());
        }

        // l'amministratore apre l'elenco delle richieste
        mvc.perform(get("/admin/richieste").with(ADMIN)).andExpect(status().isOk())
                .andExpect(model().attribute("numeroRichieste", presenti ? 1 : 0));
        if (esito == Esito.NESSUNA_RICHIESTA) {
            assertTrue(verificato.elencoRichiesteInAttesa().isEmpty());
            return;
        }
        Long id = verificato.elencoRichiesteInAttesa().get(0).id();
        String url = "/admin/richieste/" + id + (azione == Azione.APPROVA ? "/approva" : "/rifiuta");

        switch (esito) {
            case APPROVATA -> {
                mvc.perform(post(url).with(ADMIN).with(csrf())).andExpect(redirectedUrl("/admin/richieste"));
                assertTrue(verificato.haBadge(UTENTE));
                assertFalse(verificato.haRichiestaInAttesa(UTENTE));
            }
            case RIFIUTATA -> {
                mvc.perform(post(url).with(ADMIN).with(csrf())).andExpect(redirectedUrl("/admin/richieste"));
                assertFalse(verificato.haBadge(UTENTE));
                assertFalse(verificato.haRichiestaInAttesa(UTENTE));
            }
            case INVARIATA -> {
                // nessun POST: l'amministratore ha premuto Annulla
                List<RichiestaVerificaDto> richieste = verificato.elencoRichiesteInAttesa();
                assertEquals(List.of(UTENTE), richieste.stream().map(RichiestaVerificaDto::username).toList());
                assertFalse(verificato.haBadge(UTENTE));
            }
            case ERRORE_DB -> {
                Exception e = assertThrows(Exception.class, () -> mvc.perform(post(url).with(ADMIN).with(csrf())));
                assertInstanceOf(DataAccessException.class, e.getCause());
                assertTrue(verificato.haRichiestaInAttesa(UTENTE));
            }
            default -> fail("esito non previsto per " + tf);
        }
    }

    private void registra(String username) {
        RegistrazioneForm f = new RegistrazioneForm();
        f.setUsername(username);
        f.setEmail(username + "@gmail.com");
        f.setPassword("Segreta!2026");
        f.setConfermaPassword("Segreta!2026");
        account.registra(f);
    }
}
