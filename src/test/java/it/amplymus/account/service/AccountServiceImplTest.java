package it.amplymus.account.service;

import it.amplymus.account.dao.UtenteDAO;
import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AccountServiceImplTest {

    @Autowired AccountService accountService;
    @Autowired UtenteDAO utenteDAO;
    @Autowired PasswordEncoder passwordEncoder;

    private static RegistrazioneForm form(String username, String email) {
        RegistrazioneForm f = new RegistrazioneForm();
        f.setUsername(username);
        f.setEmail(email);
        f.setPassword("password123");
        f.setConfermaPassword("password123");
        return f;
    }

    @Test
    void registraSalvaInMinuscoloConPasswordCifrata() {
        UtenteDto u = accountService.registra(form("  Mario_Rossi ", "Mario@Example.IT"));

        assertEquals("mario_rossi", u.username());
        var salvato = utenteDAO.findByUsername("mario_rossi").orElseThrow();
        assertEquals("mario@example.it", salvato.getEmail());
        assertNotEquals("password123", salvato.getPassword());
        assertTrue(passwordEncoder.matches("password123", salvato.getPassword()));
        assertFalse(salvato.isVerificato());
    }

    @Test
    void usernameOEmailGiaUsatiSonoRifiutati() {
        accountService.registra(form("mario", "mario@example.it"));

        assertThrows(OperazioneNonConsentitaException.class,
                () -> accountService.registra(form("MARIO", "altra@example.it")));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> accountService.registra(form("luigi", "mario@example.it")));
    }

    @Test
    void passwordDiverseSonoRifiutate() {
        RegistrazioneForm f = form("mario", "mario@example.it");
        f.setConfermaPassword("altra-password");
        assertThrows(OperazioneNonConsentitaException.class, () -> accountService.registra(f));
    }
}
