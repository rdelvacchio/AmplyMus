package it.amplymus.social.service;

import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.ProfiloDto;
import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.social.dto.SegnalazioneForm;
import java.util.List;

/**
 * Interazioni tra utenti: profili, home, like, commenti, follow e segnalazioni.
 * "username" e' sempre l'utente autenticato; "usernameCorrente" e' null per un visitatore.
 * Se un utente, una recensione o un commento indicati non esistono si ottiene RisorsaNonTrovataException.
 */
public interface SocialService {

    /**
     * Profilo pubblico di un utente.
     *
     * @pre esiste un utente usernameProfilo
     * @post profiloProprio = (usernameProfilo = usernameCorrente)
     * @post seguitoDaUtenteCorrente e' false per il proprio profilo e per un visitatore
     * @post il database non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    ProfiloDto consultaProfilo(String usernameProfilo, String usernameCorrente);

    /**
     * Sezione "Scopri": recensioni casuali, visibile anche ai visitatori.
     *
     * @pre quante &gt; 0
     * @post al massimo quante recensioni; il database non cambia
     */
    List<RecensioneDto> consultaScopri(int quante, String usernameCorrente);

    /**
     * Sezione "Seguiti": ultime recensioni degli utenti seguiti, dalla piu' recente.
     *
     * @pre esiste un utente username; pagina &gt;= 0
     * @post lista vuota se l'utente non segue nessuno (la pagina invita a seguire qualcuno)
     */
    List<RecensioneDto> consultaSeguiti(String username, int pagina);

    /**
     * Mette like a una recensione.
     *
     * @pre esistono l'utente e la recensione
     * @post l'utente e' tra i like della recensione, una sola volta (un secondo like non cambia niente)
     */
    void aggiungiLike(String username, Long idRecensione);

    /**
     * Toglie il like a una recensione.
     *
     * @pre esistono l'utente e la recensione
     * @post l'utente non e' tra i like della recensione (se non c'era, non cambia niente)
     */
    void rimuoviLike(String username, Long idRecensione);

    /**
     * Commenta una recensione.
     *
     * @return id del commento
     * @pre esistono l'utente e la recensione; l'utente non e' amministratore
     * @pre form.testo ha da 1 a 1000 caratteri
     * @post esiste un nuovo commento sulla recensione con autore = username, testo senza spazi esterni
     *       e data = istante della pubblicazione
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente e' un amministratore
     */
    Long scriviCommento(String username, Long idRecensione, CommentoForm form);

    /**
     * Modifica un proprio commento.
     *
     * @pre esiste il commento e il suo autore e' username
     * @post il testo del commento e' form.testo senza spazi esterni
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se username non e' l'autore
     */
    void modificaCommento(String username, Long idCommento, CommentoForm form);

    /**
     * Elimina un proprio commento.
     *
     * @return id della recensione a cui apparteneva
     * @pre esiste il commento e il suo autore e' username
     * @post il commento non esiste piu', con le sue segnalazioni
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se username non e' l'autore
     */
    Long eliminaCommento(String username, Long idCommento);

    /**
     * Per la moderazione: elimina un commento senza controllare l'autore.
     *
     * @pre esiste il commento; il chiamante e' un amministratore
     * @post il commento non esiste piu', con le sue segnalazioni
     */
    void rimuoviCommento(Long idCommento);

    /**
     * Segue un utente.
     *
     * @pre esistono entrambi gli utenti e sono diversi
     * @post username segue usernameDaSeguire (se lo seguiva gia', non cambia niente)
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se si prova a seguire se stessi
     */
    void follow(String username, String usernameDaSeguire);

    /**
     * Smette di seguire un utente.
     *
     * @pre esistono entrambi gli utenti
     * @post username non segue usernameDaNonSeguire
     */
    void unfollow(String username, String usernameDaNonSeguire);

    /**
     * Segnala una recensione agli amministratori.
     *
     * @pre esistono l'utente e la recensione; l'utente non ne e' l'autore
     * @pre form.motivo ha da 1 a 500 caratteri
     * @post esiste una nuova segnalazione della recensione con autore = username, motivo senza spazi esterni
     *       e data = istante dell'invio
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente segnala una sua recensione
     */
    void segnalaRecensione(String username, Long idRecensione, SegnalazioneForm form);

    /**
     * Segnala un commento agli amministratori.
     *
     * @return id della recensione a cui appartiene il commento
     * @pre esistono l'utente e il commento; l'utente non ne e' l'autore
     * @pre form.motivo ha da 1 a 500 caratteri
     * @post esiste una nuova segnalazione del commento con autore = username
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente segnala un suo commento
     */
    Long segnalaCommento(String username, Long idCommento, SegnalazioneForm form);

    // --- per la moderazione ---

    /**
     * Tutte le segnalazioni, dalla piu' recente.
     *
     * @post ogni segnalazione indica se riguarda una RECENSIONE o un COMMENTO, il testo e l'autore del
     *       contenuto segnalato e la recensione a cui portare l'amministratore; il database non cambia
     */
    List<SegnalazioneDto> elencoSegnalazioni();

    /**
     * Archivia una segnalazione senza toccare il contenuto segnalato.
     *
     * @pre esiste la segnalazione
     * @post la segnalazione non esiste piu'; il contenuto segnalato non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la segnalazione non esiste
     */
    void rimuoviSegnalazione(Long idSegnalazione);
}
