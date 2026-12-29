package it.amplymus.integrazioneapi.service;

import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;

/**
 * Integrazione con il catalogo musicale esterno.
 * È il Target del pattern Adapter: l'unica implementazione è DeezerAdapter
 * (package integrazioneapi.deezer). Nessun altro package deve importare classi Deezer*.
 *
 * "Gestisci indisponibilità": ogni metodo, se Deezer va in timeout o risponde con errore,
 * lancia ServizioEsternoNonDisponibileException; se l'idAPI non esiste lancia RisorsaNonTrovataException.
 * Nessun metodo modifica il database.
 */
public interface IntegrazioneAPIService {

    /**
     * Cerca artisti, album e brani.
     *
     * @pre testo non vuoto e senza spazi esterni (lo garantisce CatalogoService)
     * @post al massimo 8 risultati per categoria; una categoria senza risultati e' una lista vuota
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio non risponde
     *         o risponde con errore
     */
    RisultatiRicercaDto cercaContenuti(String testo);

    /**
     * Scheda di un artista.
     *
     * @pre idApi e' un id numerico
     * @post discografia completa; generi = generi del primo album (lista vuota se l'artista non ha album)
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'artista non esiste
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio non risponde
     */
    ArtistaDto recuperaInfoArtista(String idApi);

    /**
     * Scheda di un album con i suoi brani.
     *
     * @pre idApi e' un id numerico
     * @post ogni brano ha titolo breve (senza "Remaster" e simili), durata in secondi (0 se sconosciuta)
     *       e l'artista del brano, o quello dell'album se il brano non lo indica
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'album non esiste
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio non risponde
     */
    AlbumDto recuperaInfoAlbum(String idApi);

    /**
     * Scheda di un brano.
     *
     * @pre idApi e' un id numerico
     * @post generi vuoti (il servizio non li fornisce per i brani: li aggiunge CatalogoService)
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se il brano non esiste
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio non risponde
     */
    BranoDto recuperaInfoBrano(String idApi);

    /**
     * URL dell'anteprima audio (30 s) del brano.
     *
     * @pre idApiBrano e' un id numerico
     * @post l'URL e' richiesto ogni volta (scade dopo pochi minuti) e non viene salvato
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se il brano non esiste
     * @throws it.amplymus.common.exception.ServizioEsternoNonDisponibileException se il servizio non risponde
     */
    String recuperaAnteprima(String idApiBrano);
}
