package it.amplymus.recensioni.dao;

import it.amplymus.recensioni.model.Commento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentoDAO extends JpaRepository<Commento, Long> {

    /** Consultazione commenti di una recensione (dal piu' vecchio). */
    List<Commento> findByRecensioneIdOrderByDataAsc(Long idRecensione);

    /** Numero di commenti di una recensione (per RecensioneDto). */
    long countByRecensioneId(Long idRecensione);
}
