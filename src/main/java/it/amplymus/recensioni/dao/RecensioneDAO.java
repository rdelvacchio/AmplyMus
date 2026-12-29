package it.amplymus.recensioni.dao;

import it.amplymus.account.model.Utente;
import it.amplymus.recensioni.model.Recensione;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** DAO di Recensione. Le query "ByArtistaIdApi" ecc. le genera Spring Data dal nome del metodo. */
public interface RecensioneDAO extends JpaRepository<Recensione, Long> {

    // --- Recensioni di un artista / album / brano (dalla piu' recente) ---
    List<Recensione> findByArtistaIdApiOrderByDataDesc(Long idApi);
    List<Recensione> findByAlbumIdApiOrderByDataDesc(Long idApi);
    List<Recensione> findByBranoIdApiOrderByDataDesc(Long idApi);

    // --- "una sola recensione per elemento": controllo prima del salvataggio ---
    boolean existsByAutoreUsernameAndArtistaIdApi(String username, Long idApi);
    boolean existsByAutoreUsernameAndAlbumIdApi(String username, Long idApi);
    boolean existsByAutoreUsernameAndBranoIdApi(String username, Long idApi);

    /** Recensioni pubblicate da un utente (profilo). */
    List<Recensione> findByAutoreUsernameOrderByDataDesc(String username);

    /** Seguiti: recensioni degli utenti seguiti, dalla piu' recente. */
    List<Recensione> findByAutoreInOrderByDataDesc(Collection<Utente> autori, Pageable pagina);

    /**
     * Scopri: recensioni casuali. random() funziona sia su PostgreSQL sia su H2.
     * @post al massimo quante recensioni, in ordine casuale
     */
    @Query(value = "select * from recensione order by random() limit :quante", nativeQuery = true)
    List<Recensione> findCasuali(int quante);

    /**
     * Recensione con autore gia' caricato (per la pagina di dettaglio).
     * @post se la recensione esiste, il suo autore e' gia' caricato
     */
    @Query("select r from Recensione r join fetch r.autore where r.id = :id")
    Optional<Recensione> findConAutore(Long id);

    // --- Statistiche ---
    long countByAutoreUsername(String username);

    /**
     * @post somma dei like ricevuti da tutte le recensioni di username
     */
    @Query("select count(l) from Recensione r join r.like l where r.autore.username = :username")
    long contaLikeRicevuti(String username);

    /**
     * @post numero di commenti scritti sulle recensioni di username
     */
    @Query("select count(c) from Commento c where c.recensione.autore.username = :username")
    long contaCommentiRicevuti(String username);

    /**
     * Numero di like di una recensione (per RecensioneDto).
     * @post numero di like della recensione
     */
    @Query("select count(l) from Recensione r join r.like l where r.id = :idRecensione")
    long contaLike(Long idRecensione);

    /**
     * L'utente ha gia' messo like? (un solo like per recensione)
     * @post true se e solo se username ha messo like alla recensione
     */
    @Query("select count(l) > 0 from Recensione r join r.like l where r.id = :idRecensione and l.username = :username")
    boolean haMessoLike(Long idRecensione, String username);
}
