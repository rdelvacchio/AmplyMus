package it.amplymus.verificato.dao;

import it.amplymus.verificato.model.Preferito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PreferitoDAO extends JpaRepository<Preferito, Long> {

    /** Consultazione preferiti di un utente. */
    List<Preferito> findByUtenteUsername(String username);

    // --- "lo stesso elemento non si aggiunge due volte" ---
    boolean existsByUtenteUsernameAndArtistaIdApi(String username, Long idApi);
    boolean existsByUtenteUsernameAndAlbumIdApi(String username, Long idApi);
    boolean existsByUtenteUsernameAndBranoIdApi(String username, Long idApi);

    // --- Rimozione dai preferiti ---
    Optional<Preferito> findByUtenteUsernameAndArtistaIdApi(String username, Long idApi);
    Optional<Preferito> findByUtenteUsernameAndAlbumIdApi(String username, Long idApi);
    Optional<Preferito> findByUtenteUsernameAndBranoIdApi(String username, Long idApi);
}
