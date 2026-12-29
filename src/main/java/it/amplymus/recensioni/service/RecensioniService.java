package it.amplymus.recensioni.service;

import it.amplymus.account.model.Utente;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.recensioni.dto.CommentoDto;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import java.util.Collection;
import java.util.List;

/**
 * Recensioni e commenti.
 * "username" e' sempre l'utente autenticato; "usernameCorrente" puo' essere null se chi guarda e' un visitatore
 * (serve solo a sapere se ha gia' messo like).
 * Tutti i metodi di consultazione non modificano il database.
 */
public interface RecensioniService {

    /**
     * Recensioni di un artista, album o brano, dalla piu' recente.
     *
     * @pre idApi e' un id numerico
     * @post per ogni recensione, likeDaUtenteCorrente e' true solo se usernameCorrente ha messo like
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se idApi non e' numerico
     */
    List<RecensioneDto> consultaRecensioni(TipoContenuto tipo, String idApi, String usernameCorrente);

    /**
     * Commenti di una recensione, dal piu' vecchio.
     *
     * @return lista vuota se la recensione non ha commenti
     */
    List<CommentoDto> consultaCommenti(Long idRecensione);

    /**
     * Pubblica una recensione.
     *
     * @param username autore, utente autenticato
     * @param form     titolo, testo e valutazione gia' validati
     * @return id della recensione creata
     * @pre esiste un utente con questo username e non e' amministratore
     * @pre l'utente non ha gia' recensito il contenuto (tipo, idApi)
     * @pre form rispetta i vincoli di RecensioneForm: titolo 1..100, testo 1..2000 caratteri (spazi esterni
     *      esclusi), valutazione 1..5
     * @pre idApi e' l'id di un contenuto esistente del tipo indicato
     * @post esiste una nuova recensione con autore = username, contenuto = (tipo, idApi), titolo e testo senza
     *       spazi esterni, valutazione = form.valutazione e data = istante della pubblicazione
     * @post il contenuto e' salvato nel catalogo, se non c'era
     * @post il badge "verificato" mostrato e' quello dell'autore
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente ha gia' recensito il
     *         contenuto o e' un amministratore (nessuna recensione viene creata)
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente o il contenuto non esistono
     * @throws org.springframework.dao.DataAccessException se il salvataggio nel database non riesce
     */
    Long scriviRecensione(String username, TipoContenuto tipo, String idApi, RecensioneForm form);

    /**
     * Modifica una propria recensione.
     *
     * @pre esiste la recensione idRecensione e il suo autore e' username
     * @pre l'autore non e' amministratore
     * @pre form rispetta i vincoli di RecensioneForm
     * @post titolo, testo e valutazione sono quelli del form; autore, contenuto e data non cambiano
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la recensione non esiste
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se username non e' l'autore
     *         o e' un amministratore (la recensione non cambia)
     */
    void modificaRecensione(String username, Long idRecensione, RecensioneForm form);

    /**
     * Elimina una propria recensione.
     *
     * @pre esiste la recensione idRecensione e il suo autore e' username
     * @post la recensione non esiste piu', e con lei i suoi like, commenti e segnalazioni
     * @post il contenuto recensito e' eliminato dal catalogo se non lo usa piu' nessuno
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la recensione non esiste
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se username non e' l'autore
     */
    void eliminaRecensione(String username, Long idRecensione);

    /**
     * Per la moderazione: elimina una recensione senza controllare l'autore.
     *
     * @pre esiste la recensione idRecensione; il chiamante e' un amministratore
     * @post come {@link #eliminaRecensione(String, Long)}
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la recensione non esiste
     */
    void rimuoviRecensione(Long idRecensione);

    /**
     * Una recensione, con numero di like e di commenti.
     *
     * @pre esiste la recensione idRecensione
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la recensione non esiste
     */
    RecensioneDto trovaPerId(Long idRecensione, String usernameCorrente);

    /**
     * Id della recensione che l'utente ha gia' scritto su quel contenuto.
     *
     * @return l'id, oppure null se username e' null o l'utente non ha recensito il contenuto
     * @pre idApi e' un id numerico
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se idApi non e' numerico
     */
    Long idRecensioneDi(String username, TipoContenuto tipo, String idApi);

    /** Recensioni scritte da un utente, dalla piu' recente (lista vuota se nessuna). */
    List<RecensioneDto> recensioniDiUtente(String username, String usernameCorrente);

    /**
     * Recensioni prese a caso (sezione Scopri).
     *
     * @pre quante &gt; 0
     * @post la lista ha al massimo quante elementi
     */
    List<RecensioneDto> recensioniCasuali(int quante, String usernameCorrente);

    /**
     * Ultime recensioni scritte da un gruppo di utenti (sezione Seguiti), dalla piu' recente.
     *
     * @pre autori != null, pagina &gt;= 0, perPagina &gt; 0
     * @post lista vuota se autori e' vuoto (senza interrogare il database)
     * @post la lista ha al massimo perPagina elementi
     */
    List<RecensioneDto> recensioniDiAutori(Collection<Utente> autori, int pagina, int perPagina, String usernameCorrente);

    /** Numero di recensioni scritte dall'utente. */
    long contaRecensioni(String username);

    /** Numero di like ricevuti su tutte le recensioni dell'utente. */
    long contaLikeRicevuti(String username);

    /** Numero di commenti ricevuti su tutte le recensioni dell'utente. */
    long contaCommentiRicevuti(String username);

    // --- supporto per Social (like, commenti, segnalazioni), sempre dentro la sua transazione ---

    /**
     * @pre esiste la recensione idRecensione
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la recensione non esiste
     */
    Recensione trovaEntita(Long idRecensione);

    /**
     * @pre esiste il commento idCommento
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se il commento non esiste
     */
    Commento trovaCommento(Long idCommento);

    /**
     * Salva un commento gia' compilato (autore, recensione, testo, data).
     *
     * @return id del commento salvato
     * @pre commento != null con autore, recensione, testo e data impostati
     * @post il commento esiste nel database
     */
    Long salvaCommento(Commento commento);

    /**
     * Elimina un commento.
     *
     * @pre il commento esiste
     * @post il commento non esiste piu' e non compare tra i commenti della sua recensione
     */
    void eliminaCommento(Commento commento);
}
