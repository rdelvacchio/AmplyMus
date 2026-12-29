package it.amplymus.account.dao;

import it.amplymus.account.model.Utente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * DAO dell'entity Utente. E' un'interfaccia: l'implementazione la genera Spring Data JPA
 * a partire dal NOME dei metodi (query derivate). Non va scritta nessuna classe Impl.
 */
public interface UtenteDAO extends JpaRepository<Utente, Long> {

    Optional<Utente> findByUsername(String username);

    /**
     * Elimina l'utente direttamente nel database: recensioni, commenti, like, follow, playlist, preferiti,
     * segnalazioni e richieste spariscono con ON DELETE CASCADE. clearAutomatically svuota la memoria
     * di Hibernate, che altrimenti terrebbe oggetti collegati a un utente che non esiste piu'.
     * @post l'utente non esiste piu'; il database elimina a cascata tutti i suoi dati
     * e la cache di Hibernate viene svuotata
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Utente u where u.id = :id")
    void eliminaPerId(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    /** Ricerca utenti. */
    List<Utente> findByUsernameContainingIgnoreCaseOrderByUsername(String testo);

    /**
     * Numero di follower di un utente (per il profilo).
     * @post numero di utenti che seguono l'utente idUtente
     */
    @Query("select count(u) from Utente u join u.seguiti s where s.id = :idUtente")
    long contaFollower(Long idUtente);

    /**
     * Numero di utenti seguiti (per il profilo).
     * @post numero di utenti seguiti dall'utente idUtente
     */
    @Query("select count(s) from Utente u join u.seguiti s where u.id = :idUtente")
    long contaSeguiti(Long idUtente);

    /**
     * "follower segue seguito?" (bottone Segui / Smetti di seguire).
     * @post true se e solo se follower segue seguito
     */
    @Query("select count(s) > 0 from Utente u join u.seguiti s where u.username = :follower and s.username = :seguito")
    boolean segue(String follower, String seguito);
}
