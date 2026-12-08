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
 */
public interface RecensioniService {

    /** Recensioni di un artista, album o brano, dalla piu' recente. */
    List<RecensioneDto> consultaRecensioni(TipoContenuto tipo, String idApi, String usernameCorrente);

    /** Commenti di una recensione, dal piu' vecchio. */
    List<CommentoDto> consultaCommenti(Long idRecensione);

    /**
     * Pubblica una recensione.
     * @return id della recensione creata
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente ha gia' recensito il contenuto
     */
    Long scriviRecensione(String username, TipoContenuto tipo, String idApi, RecensioneForm form);

    /** @throws it.amplymus.common.exception.OperazioneNonConsentitaException se username non e' l'autore */
    void modificaRecensione(String username, Long idRecensione, RecensioneForm form);

    /** Elimina una propria recensione con like, commenti e segnalazioni. */
    void eliminaRecensione(String username, Long idRecensione);

    /** Per la moderazione: elimina senza controllare l'autore. */
    void rimuoviRecensione(Long idRecensione);

    RecensioneDto trovaPerId(Long idRecensione, String usernameCorrente);

    /** Id della recensione che l'utente ha gia' scritto su quel contenuto, oppure null. */
    Long idRecensioneDi(String username, TipoContenuto tipo, String idApi);

    List<RecensioneDto> recensioniDiUtente(String username, String usernameCorrente);

    /** Recensioni prese a caso (sezione Scopri). */
    List<RecensioneDto> recensioniCasuali(int quante, String usernameCorrente);

    /** Ultime recensioni scritte da un gruppo di utenti (sezione Seguiti). */
    List<RecensioneDto> recensioniDiAutori(Collection<Utente> autori, int pagina, int perPagina, String usernameCorrente);

    long contaRecensioni(String username);

    long contaLikeRicevuti(String username);

    long contaCommentiRicevuti(String username);

    // --- supporto per Social (like, commenti, segnalazioni), sempre dentro la sua transazione ---

    Recensione trovaEntita(Long idRecensione);

    Commento trovaCommento(Long idCommento);

    /** @return id del commento salvato */
    Long salvaCommento(Commento commento);

    void eliminaCommento(Commento commento);
}
