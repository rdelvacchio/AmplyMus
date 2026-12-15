package it.amplymus.account.service;

import it.amplymus.account.dao.UtenteDAO;
import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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
}
