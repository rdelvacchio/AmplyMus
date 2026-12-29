package it.amplymus.catalogo.service;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.catalogo.model.ContenutoAPI;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;

import java.util.List;

/**
 * Catalogo musicale (Facade): unico punto d'accesso a ricerca, schede dei contenuti
 * e contenuti salvati nel database. I metodi che passano da Deezer possono lanciare
 * ServizioEsternoNonDisponibileException (Deezer non risponde) o RisorsaNonTrovataException (id inesistente).
 * Un id valido e' un numero intero positivo.
 */
public interface CatalogoService {

    /** Lunghezza massima del testo di ricerca (contato senza spazi iniziali e finali). */
    int RICERCA_MAX = 100;

    /**
     * Ricerca di artisti, album e brani per testo.
     *
     * @param titolo testo cercato
     * @return artisti, album e brani trovati; ogni lista puo' essere vuota
     * @pre il controllo della lunghezza (1..RICERCA_MAX) e' fatto dal chiamante
     * @post se titolo e' null, vuoto o di soli spazi: tre liste vuote, senza interrogare il servizio esterno
     * @post altrimenti il servizio esterno riceve il testo senza spazi iniziali e finali
     * @post il database non cambia
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio esterno non risponde
     */
    RisultatiRicercaDto ricercaContenuti(String titolo);

    /**
     * Ricerca utenti per username.
     *
     * @param username parte dello username
     * @return utenti trovati (lista vuota se username e' null, vuoto o di soli spazi)
     * @post il database non cambia
     */
    List<UtenteDto> ricercaUtenti(String username);

    /**
     * Scheda artista: discografia e generi.
     *
     * @pre idApi e' un id valido di un artista
     * @post il database non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'id non e' valido o l'artista non esiste
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio esterno non risponde
     */
    ArtistaDto consultaInfoArtista(String idApi);

    /**
     * Scheda album: copertina, artista, generi e brani.
     *
     * @pre idApi e' un id valido di un album
     * @post il database non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'id non e' valido o l'album non esiste
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio esterno non risponde
     */
    AlbumDto consultaInfoAlbum(String idApi);

    /**
     * Scheda brano: artista, album, copertina, generi e anteprima.
     *
     * @pre idApi e' un id valido di un brano
     * @post se il brano non ha generi propri e ha un album, i generi sono quelli dell'album
     * @post il database non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'id non e' valido o il brano non esiste
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio esterno non risponde
     */
    BranoDto consultaInfoBrano(String idApi);

    /**
     * URL mp3 dell'anteprima da 30 secondi.
     *
     * @pre idApiBrano e' un id valido di un brano
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'id non e' valido
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio esterno non risponde
     */
    String ascoltaAnteprima(String idApiBrano);

    /**
     * Restituisce il contenuto salvato nel database, salvandolo se non c'e' ancora
     * (dopo aver controllato su Deezer che esista). Serve a recensioni, preferiti e playlist.
     *
     * @pre idApi e' un id valido di un contenuto del tipo indicato
     * @post esiste nel database un contenuto di quel tipo con quell'id, ed e' quello restituito
     * @post se c'era gia', il servizio esterno non viene interrogato
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'id non e' valido o il contenuto non
     *         esiste (nel database non viene salvato nulla)
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio esterno non risponde
     */
    ContenutoAPI ottieniOCrea(TipoContenuto tipo, String idApi);

    /**
     * Titolo, artista e immagine di un contenuto, per mostrarlo nelle liste (recensioni, preferiti, playlist).
     * I dati restano in memoria per non richiederli a Deezer a ogni pagina.
     *
     * @pre tipo != null
     * @post una seconda richiesta dello stesso contenuto non interroga il servizio esterno
     * @post se il servizio esterno non risponde o il contenuto non esiste, restituisce un contenuto con titolo
     *       "Contenuto non disponibile" (non lancia eccezioni e non lo tiene in memoria)
     */
    ContenutoDto descriviContenuto(TipoContenuto tipo, String idApi);

    /**
     * Come {@link #descriviContenuto(TipoContenuto, String)}, partendo dall'entity.
     *
     * @pre contenuto != null
     */
    ContenutoDto descriviContenuto(ContenutoAPI contenuto);

    /**
     * Elimina dal database artisti, album e brani che non sono piu' usati da nessuna recensione,
     * preferito o playlist. Va chiamato dopo ogni eliminazione.
     *
     * @post ogni contenuto rimasto nel database e' usato da almeno una recensione, un preferito o una playlist
     */
    void eliminaContenutiInutilizzati();
}
