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
 */
public interface IntegrazioneAPIService {

    RisultatiRicercaDto cercaContenuti(String testo);

    ArtistaDto recuperaInfoArtista(String idApi);

    AlbumDto recuperaInfoAlbum(String idApi);

    BranoDto recuperaInfoBrano(String idApi);

    /** URL dell'anteprima audio (30 s) del brano. */
    String recuperaAnteprima(String idApiBrano);
}
