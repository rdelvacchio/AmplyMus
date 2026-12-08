package it.amplymus.catalogo.dto;

import it.amplymus.common.enums.TipoContenuto;

/**
 * Riferimento leggero a un contenuto (per liste: preferiti, brani di una playlist, oggetto di una recensione).
 * Nel database c'e' solo l'id Deezer: titolo, nomeArtista e immagineUrl li riempie il service leggendoli da Deezer.
 *
 * @param nomeArtista  nome dell'artista (null se il contenuto e' esso stesso un artista)
 * @param immagineUrl  copertina dell'album/brano o foto dell'artista
 */
public record ContenutoDto(TipoContenuto tipo, String idApi, String titolo,
                           String nomeArtista, String immagineUrl) {

    /** Percorso della scheda del contenuto, es. "/album/6237061". Usato dai template. */
    public String percorso() {
        return "/" + tipo.name().toLowerCase() + "/" + idApi;
    }
}
