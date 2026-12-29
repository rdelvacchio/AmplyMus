package it.amplymus.verificato.service;

import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.verificato.dto.PlaylistDto;
import it.amplymus.verificato.dto.PlaylistForm;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
import it.amplymus.verificato.dto.StatisticheDto;
import java.util.List;

/**
 * Funzioni degli utenti verificati: richiesta di verifica, statistiche, playlist e preferiti.
 * Le operazioni riservate controllano il ruolo anche qui (oltre che in SecurityConfig)
 * e, se manca, lanciano OperazioneNonConsentitaException.
 * "Verificato" significa: utente con badge e non amministratore.
 */
public interface VerificatoService {

    /**
     * Invia la richiesta di verifica.
     *
     * @pre esiste un utente username, non amministratore e non ancora verificato
     * @pre l'utente non ha gia' una richiesta in attesa
     * @pre form.motivazione ha da 1 a 1000 caratteri
     * @post esiste una richiesta in attesa dell'utente con motivazione senza spazi esterni e data = istante dell'invio
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente e' amministratore,
     *         e' gia' verificato o ha gia' una richiesta in attesa (nessuna richiesta viene creata)
     */
    void inviaRichiestaVerifica(String username, RichiestaVerificaForm form);

    /** L'utente ha una richiesta di verifica in attesa? Il database non cambia. */
    boolean haRichiestaInAttesa(String username);

    /**
     * Badge "verificato".
     *
     * @pre esiste un utente username
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    boolean haBadge(String username);

    /**
     * Statistiche del profilo.
     *
     * @post numero di recensioni scritte, like e commenti ricevuti dall'utente; il database non cambia
     */
    StatisticheDto consultaStatistiche(String username);

    /**
     * Crea una playlist vuota.
     *
     * @return id della playlist
     * @pre l'utente e' verificato; form.titolo ha da 1 a 100 caratteri
     * @post esiste una nuova playlist senza brani, con autore = username e titolo senza spazi esterni
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente non e' verificato
     */
    Long creaPlaylist(String username, PlaylistForm form);

    /**
     * Rinomina una propria playlist.
     *
     * @pre l'utente e' verificato; esiste la playlist e il suo autore e' username
     * @post il titolo della playlist e' form.titolo senza spazi esterni; i brani non cambiano
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la playlist non esiste
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente non e' verificato
     *         o la playlist non e' sua
     */
    void rinominaPlaylist(String username, Long idPlaylist, PlaylistForm form);

    /**
     * Aggiunge un brano in fondo a una propria playlist.
     *
     * @pre l'utente e' verificato; esiste la playlist e il suo autore e' username
     * @pre idApiBrano e' l'id di un brano esistente, non ancora nella playlist
     * @post il brano e' l'ultimo della playlist; il brano e' salvato nel catalogo, se non c'era
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente non e' verificato,
     *         la playlist non e' sua o il brano e' gia' presente (la playlist non cambia)
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la playlist o il brano non esistono
     */
    void aggiungiBrano(String username, Long idPlaylist, String idApiBrano);

    /**
     * Toglie un brano da una propria playlist.
     *
     * @pre l'utente e' verificato; esiste la playlist e il suo autore e' username
     * @post il brano non e' nella playlist (se non c'era, la playlist non cambia)
     * @post il brano e' eliminato dal catalogo se non lo usa piu' nessuno
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente non e' verificato
     *         o la playlist non e' sua
     */
    void rimuoviBrano(String username, Long idPlaylist, String idApiBrano);

    /**
     * Elimina una propria playlist.
     *
     * @pre l'utente e' verificato; esiste la playlist e il suo autore e' username
     * @post la playlist non esiste piu'; i brani che non usa piu' nessuno sono eliminati dal catalogo
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la playlist non esiste
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente non e' verificato
     *         o la playlist non e' sua
     */
    void eliminaPlaylist(String username, Long idPlaylist);

    /**
     * Dettaglio di una playlist, visibile a tutti.
     *
     * @pre esiste la playlist
     * @post brani nell'ordine di inserimento, numeroBrani = numero di brani; il database non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la playlist non esiste
     */
    PlaylistDto trovaPlaylist(Long idPlaylist);

    /**
     * Playlist di un utente, ordinate per titolo.
     *
     * @post per ogni playlist c'e' il numero di brani, non i brani (per l'elenco basta il numero)
     */
    List<PlaylistDto> consultaPlaylist(String usernameProprietario);

    /**
     * Aggiunge un contenuto ai preferiti.
     *
     * @pre l'utente e' verificato; idApi e' l'id di un contenuto esistente del tipo indicato
     * @post il contenuto e' tra i preferiti dell'utente, una sola volta (se c'era gia', non cambia niente)
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente non e' verificato
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se il contenuto non esiste
     */
    void aggiungiPreferito(String username, TipoContenuto tipo, String idApi);

    /**
     * Toglie un contenuto dai preferiti.
     *
     * @post il contenuto non e' tra i preferiti dell'utente (se non c'era, non cambia niente)
     * @post il contenuto e' eliminato dal catalogo se non lo usa piu' nessuno
     */
    void rimuoviPreferito(String username, TipoContenuto tipo, String idApi);

    /**
     * Il contenuto e' tra i preferiti dell'utente?
     *
     * @return false se username e' null (visitatore) o idApi non e' numerico
     */
    boolean isPreferito(String username, TipoContenuto tipo, String idApi);

    /** Preferiti di un utente, con titolo, artista e immagine. Il database non cambia. */
    List<ContenutoDto> consultaPreferiti(String usernameProprietario);

    // --- per la moderazione ---

    /**
     * Richieste di verifica in attesa, dalla piu' vecchia.
     *
     * @post lista vuota se non ci sono richieste; il database non cambia
     */
    List<RichiestaVerificaDto> elencoRichiesteInAttesa();

    /**
     * Approva una richiesta: rende l'utente verificato ed elimina la richiesta, in una sola transazione.
     *
     * @pre esiste la richiesta; il suo utente non e' amministratore
     * @post l'utente e' verificato e la richiesta non e' piu' in attesa
     * @post se il salvataggio non riesce, la transazione e' annullata: la richiesta resta in attesa
     *       e l'utente resta non verificato
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la richiesta non esiste
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente e' un amministratore
     * @throws org.springframework.dao.DataAccessException se il salvataggio nel database non riesce
     */
    void approvaRichiesta(Long idRichiesta);

    /**
     * Rifiuta una richiesta.
     *
     * @pre esiste la richiesta
     * @post la richiesta non e' piu' in attesa; l'utente resta non verificato e puo' inviarne una nuova
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se la richiesta non esiste
     */
    void rifiutaRichiesta(Long idRichiesta);
}
