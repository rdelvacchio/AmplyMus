package it.amplymus.verificato.dao;

import it.amplymus.verificato.model.RichiestaVerifica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Ogni riga presente è una richiesta in attesa: dopo approvazione o rifiuto viene eliminata. */
public interface RichiestaVerificaDAO extends JpaRepository<RichiestaVerifica, Long> {

    /** l'utente ha già una richiesta in attesa? */
    boolean existsByUtenteUsername(String username);

    /** richieste in attesa, dalla più vecchia. */
    List<RichiestaVerifica> findAllByOrderByDataAsc();
}
