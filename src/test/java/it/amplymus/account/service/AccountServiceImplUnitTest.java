package it.amplymus.account.service;

import it.amplymus.account.dao.UtenteDAO;
import it.amplymus.account.dto.ModificaProfiloForm;
import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static it.amplymus.testutil.Entita.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit test di AccountServiceImpl: niente Spring e niente database.
 * Le dipendenze (DAO, encoder, CatalogoService) sono sostituite da mock di Mockito.
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceImplUnitTest {

    @Mock UtenteDAO utenteDAO;                 // finto DAO: risponde come diciamo noi con when(...)
    @Mock PasswordEncoder passwordEncoder;     // finto BCrypt
    @Mock CatalogoService catalogoService;     // non serve per registra(), ma il costruttore lo vuole

    @InjectMocks AccountServiceImpl service;   // la classe VERA sotto test, con i mock dentro

    private RegistrazioneForm form;

    @BeforeEach
    void preparaForm() {
        form = new RegistrazioneForm();
        form.setUsername("  Mario.Rossi ");
        form.setEmail("Mario@Example.COM");
        form.setPassword("Segreta1!");
        form.setConfermaPassword("Segreta1!");
    }

    @Test
    @DisplayName("Registrazione valida: salva username/email in minuscolo e la password cifrata")
    void registraConDatiValidi() {
        // ARRANGE: diciamo ai mock come rispondere
        when(utenteDAO.existsByUsername("mario.rossi")).thenReturn(false);
        when(utenteDAO.existsByEmail("mario@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Segreta1!")).thenReturn("HASH");
        when(utenteDAO.save(any(Utente.class))).thenAnswer(inv -> inv.getArgument(0));

        // ACT: chiamiamo il metodo vero
        UtenteDto risultato = service.registra(form);

        // ASSERT: controlliamo il risultato...
        assertEquals("mario.rossi", risultato.username());
        assertFalse(risultato.verificato());

        // ...e cosa e' stato passato al DAO (ArgumentCaptor "cattura" l'oggetto salvato)
        ArgumentCaptor<Utente> salvato = ArgumentCaptor.forClass(Utente.class);
        verify(utenteDAO).save(salvato.capture());
        assertEquals("mario@example.com", salvato.getValue().getEmail());
        assertEquals("HASH", salvato.getValue().getPassword());   // mai la password in chiaro
    }

    @Test
    @DisplayName("Password e conferma diverse: errore e nessun salvataggio")
    void registraConPasswordDiverse() {
        form.setConfermaPassword("Altra1!xx");

        OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class,
                () -> service.registra(form));

        assertEquals("Le due password non coincidono", e.getMessage());
        verifyNoInteractions(utenteDAO, passwordEncoder);   // si ferma prima di toccare il DAO
    }

    @Test
    @DisplayName("Username gia' in uso: errore e nessun salvataggio")
    void registraConUsernameGiaInUso() {
        when(utenteDAO.existsByUsername("mario.rossi")).thenReturn(true);

        OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class,
                () -> service.registra(form));

        assertEquals("Username gia' in uso", e.getMessage());
        verify(utenteDAO, never()).save(any());
    }

    @Test
    @DisplayName("Email gia' registrata: errore e nessun salvataggio")
    void registraConEmailGiaRegistrata() {
        when(utenteDAO.existsByUsername("mario.rossi")).thenReturn(false);
        when(utenteDAO.existsByEmail("mario@example.com")).thenReturn(true);

        OperazioneNonConsentitaException e = assertThrows(OperazioneNonConsentitaException.class,
                () -> service.registra(form));

        assertEquals("Email gia' registrata", e.getMessage());
        verify(utenteDAO, never()).save(any());
    }

    // ================================================================= modifica profilo

    private ModificaProfiloForm modifica(String email, String bio, String nuovaPassword) {
        ModificaProfiloForm f = new ModificaProfiloForm();
        f.setEmail(email);
        f.setBio(bio);
        f.setNuovaPassword(nuovaPassword);
        return f;
    }

    @Test
    @DisplayName("Modifica profilo: nuova email libera, bio e password valide")
    void modificaProfiloValida() {
        Utente mario = utente(1, "mario");
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(mario));
        when(utenteDAO.existsByEmail("nuova@example.com")).thenReturn(false);
        when(passwordEncoder.encode("NuovaPass1!")).thenReturn("HASH2");

        service.modificaProfilo("mario", modifica(" Nuova@Example.com ", "  Amo il jazz ", "NuovaPass1!"));

        assertEquals("nuova@example.com", mario.getEmail());
        assertEquals("Amo il jazz", mario.getBio());
        assertEquals("HASH2", mario.getPassword());
    }

    @Test
    @DisplayName("Modifica profilo: stessa email e password vuota lasciano tutto com'e'")
    void modificaProfiloSenzaCambi() {
        Utente mario = utente(1, "mario");
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(mario));

        service.modificaProfilo("mario", modifica("mario@example.com", "   ", ""));

        assertNull(mario.getBio());                         // bio vuota salvata come null
        assertEquals("HASH", mario.getPassword());          // password invariata
        verify(utenteDAO, never()).existsByEmail(anyString());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Modifica profilo: password null non viene cambiata")
    void modificaProfiloPasswordNull() {
        Utente mario = utente(1, "mario");
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(mario));

        service.modificaProfilo("mario", modifica("mario@example.com", null, null));

        assertEquals("HASH", mario.getPassword());
    }

    @Test
    @DisplayName("Modifica profilo: email gia' usata da un altro utente")
    void modificaProfiloEmailOccupata() {
        Utente mario = utente(1, "mario");
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(mario));
        when(utenteDAO.existsByEmail("giulia@example.com")).thenReturn(true);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> service.modificaProfilo("mario", modifica("giulia@example.com", null, null)));
        assertEquals("mario@example.com", mario.getEmail());
    }

    @Test
    @DisplayName("Modifica profilo: nuova password troppo corta")
    void modificaProfiloPasswordCorta() {
        Utente mario = utente(1, "mario");
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(mario));

        assertThrows(OperazioneNonConsentitaException.class,
                () -> service.modificaProfilo("mario", modifica("mario@example.com", null, "Ab1!")));
        assertEquals("HASH", mario.getPassword());
    }

    // ================================================================= altri metodi

    @Test
    @DisplayName("Elimina account: cancella l'utente e i contenuti non piu' usati")
    void eliminaAccount() {
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(utente(1, "mario")));

        service.eliminaAccount("mario");

        verify(utenteDAO).eliminaPerId(1L);
        verify(catalogoService).eliminaContenutiInutilizzati();
    }

    @Test
    @DisplayName("Utente inesistente: errore 'non trovato'")
    void utenteInesistente() {
        when(utenteDAO.findByUsername("nessuno")).thenReturn(Optional.empty());

        assertThrows(RisorsaNonTrovataException.class, () -> service.trovaPerUsername("nessuno"));
        verify(utenteDAO, never()).eliminaPerId(any());
    }

    @Test
    @DisplayName("Lo username viene cercato in minuscolo e senza spazi")
    void trovaEntitaMinuscolo() {
        Utente mario = utente(1, "mario");
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(mario));

        assertSame(mario, service.trovaEntita("  MARIO "));
    }

    @Test
    @DisplayName("Ricerca utenti: testo senza spazi esterni, risultati come DTO")
    void cercaPerUsername() {
        when(utenteDAO.findByUsernameContainingIgnoreCaseOrderByUsername("giu"))
                .thenReturn(List.of(verificato(2, "giulia.rossi")));

        List<UtenteDto> trovati = service.cercaPerUsername("  giu ");

        assertEquals("giulia.rossi", trovati.get(0).username());
        assertTrue(trovati.get(0).verificato());
    }

    @Test
    @DisplayName("Imposta verificato: l'utente ottiene lo stato verificato")
    void impostaVerificato() {
        Utente luca = utente(1, "luca.moretti");
        when(utenteDAO.findById(1L)).thenReturn(Optional.of(luca));

        service.impostaVerificato(1L, true);

        assertTrue(luca.isVerificato());
    }

    @Test
    @DisplayName("Imposta verificato su un amministratore: operazione non consentita")
    void impostaVerificatoAdmin() {
        Utente admin = amministratore(9, "admin");
        when(utenteDAO.findById(9L)).thenReturn(Optional.of(admin));

        assertThrows(OperazioneNonConsentitaException.class, () -> service.impostaVerificato(9L, true));
        assertFalse(admin.isVerificato());
    }

    @Test
    @DisplayName("Togli verificato a un amministratore: consentito")
    void togliVerificatoAdmin() {
        Utente admin = amministratore(9, "admin");
        when(utenteDAO.findById(9L)).thenReturn(Optional.of(admin));

        service.impostaVerificato(9L, false);

        assertFalse(admin.isVerificato());
    }

    @Test
    @DisplayName("Imposta verificato su un utente inesistente: errore 'non trovato'")
    void impostaVerificatoInesistente() {
        when(utenteDAO.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RisorsaNonTrovataException.class, () -> service.impostaVerificato(99L, true));
    }

    @Test
    @DisplayName("Contatori follower e seguiti: chiesti al DAO con l'id dell'utente")
    void contatori() {
        when(utenteDAO.findByUsername("mario")).thenReturn(Optional.of(utente(1, "mario")));
        when(utenteDAO.contaFollower(1L)).thenReturn(4L);
        when(utenteDAO.contaSeguiti(1L)).thenReturn(2L);

        assertEquals(4, service.contaFollower("mario"));
        assertEquals(2, service.contaSeguiti("mario"));
    }

    @Test
    @DisplayName("segue: falso per l'ospite, altrimenti chiede al DAO in minuscolo")
    void segue() {
        when(utenteDAO.segue("luca.moretti", "giulia.rossi")).thenReturn(true);

        assertFalse(service.segue(null, "giulia.rossi"));
        assertTrue(service.segue("Luca.Moretti", "Giulia.Rossi"));
    }

    @Test
    @DisplayName("Registrazione con username null: trattato come vuoto")
    void registraUsernameNull() {
        form.setUsername(null);
        when(utenteDAO.existsByUsername("")).thenReturn(true);

        assertThrows(OperazioneNonConsentitaException.class, () -> service.registra(form));
    }
}
