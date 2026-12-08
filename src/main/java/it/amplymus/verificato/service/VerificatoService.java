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
 */
public interface VerificatoService {

    /**
     * Invia la richiesta di verifica.
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'utente e' gia' verificato
     *         o ha gia' una richiesta in attesa
     */
    void inviaRichiestaVerifica(String username, RichiestaVerificaForm form);

    /** L'utente ha una richiesta di verifica in attesa? */
    boolean haRichiestaInAttesa(String username);

    /** Badge "verificato". */
    boolean haBadge(String username);

    /** Recensioni scritte, like e commenti ricevuti. */
    StatisticheDto consultaStatistiche(String username);

    /** @return id della playlist */
    Long creaPlaylist(String username, PlaylistForm form);

    void rinominaPlaylist(String username, Long idPlaylist, PlaylistForm form);

    /** Aggiunge un brano in fondo alla playlist (non due volte lo stesso). */
    void aggiungiBrano(String username, Long idPlaylist, String idApiBrano);

    void rimuoviBrano(String username, Long idPlaylist, String idApiBrano);

    void eliminaPlaylist(String username, Long idPlaylist);

    /** Dettaglio di una playlist, visibile a tutti. */
    PlaylistDto trovaPlaylist(Long idPlaylist);

    /** Playlist di un utente (senza i dettagli dei brani: per l'elenco basta il numero). */
    List<PlaylistDto> consultaPlaylist(String usernameProprietario);

    /** Aggiunge ai preferiti (non due volte). */
    void aggiungiPreferito(String username, TipoContenuto tipo, String idApi);

    void rimuoviPreferito(String username, TipoContenuto tipo, String idApi);

    boolean isPreferito(String username, TipoContenuto tipo, String idApi);

    List<ContenutoDto> consultaPreferiti(String usernameProprietario);

    // --- per la moderazione ---

    List<RichiestaVerificaDto> elencoRichiesteInAttesa();

    /** Rende l'utente verificato ed elimina la richiesta, in una sola transazione. */
    void approvaRichiesta(Long idRichiesta);

    /** Elimina la richiesta: l'utente resta non verificato e puo' inviarne una nuova. */
    void rifiutaRichiesta(Long idRichiesta);
}
