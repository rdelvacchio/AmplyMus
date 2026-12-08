package it.amplymus.social.dao;

import it.amplymus.social.model.Segnalazione;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SegnalazioneDAO extends JpaRepository<Segnalazione, Long> {

    /** Consultazione segnalazioni (dalla piu' recente). */
    List<Segnalazione> findAllByOrderByDataDesc();
}
