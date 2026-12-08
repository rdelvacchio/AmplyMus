package it.amplymus.account.dao;

import it.amplymus.account.model.Utente;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test del DAO Utente su H2 con lo schema vero (Flyway V1).
 * Ogni test e' in una transazione annullata alla fine (@Transactional).
 */
@SpringBootTest
@Transactional                 // ogni test viene annullato alla fine: il DB resta pulito
@ActiveProfiles("test")
public class UtenteDAOTest {

    @Autowired
    private UtenteDAO utenteDAO;

    public static Utente nuovo(String username) {
        Utente u = new Utente();
        u.setUsername(username);
        u.setEmail(username + "@example.com");
        u.setPassword("$2a$10$hashfinto");
        return u;
    }

    @Test
    void salvaETrovaPerUsername() {
        utenteDAO.save(nuovo("mario"));
        assertThat(utenteDAO.findByUsername("mario")).isPresent();
        assertThat(utenteDAO.existsByEmail("mario@example.com")).isTrue();
    }

    @Test
    void usernameDuplicatoRifiutato() {
        utenteDAO.saveAndFlush(nuovo("mario"));
        assertThatThrownBy(() -> utenteDAO.saveAndFlush(nuovo("mario")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void followEContatori() {
        Utente a = utenteDAO.save(nuovo("anna"));
        Utente b = utenteDAO.save(nuovo("bruno"));
        a.getSeguiti().add(b);
        utenteDAO.flush();
        assertThat(utenteDAO.segue("anna", "bruno")).isTrue();
        assertThat(utenteDAO.segue("bruno", "anna")).isFalse();
        assertThat(utenteDAO.contaFollower(b.getId())).isEqualTo(1);
        assertThat(utenteDAO.contaSeguiti(a.getId())).isEqualTo(1);
    }

    @Test
    void ricercaPerUsername() {
        utenteDAO.save(nuovo("lucamoretti"));
        utenteDAO.save(nuovo("gianluca"));
        utenteDAO.save(nuovo("sara"));
        assertThat(utenteDAO.findByUsernameContainingIgnoreCaseOrderByUsername("LUCA"))
                .extracting(Utente::getUsername).containsExactly("gianluca", "lucamoretti");
    }
}
