package it.amplymus.verificato.dao;

import it.amplymus.verificato.model.Playlist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlaylistDAO extends JpaRepository<Playlist, Long> {

    /** Consultazione playlist di un utente. */
    List<Playlist> findByAutoreUsernameOrderByTitolo(String username);
}
