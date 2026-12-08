package it.amplymus.verificato.dto;

import it.amplymus.catalogo.dto.ContenutoDto;

import java.util.List;

/**
 * Playlist pronta per la vista.
 * @param brani lista vuota negli elenchi (basta numeroBrani), piena nella pagina della playlist
 */
public record PlaylistDto(Long id, String titolo, String autoreUsername, int numeroBrani, List<ContenutoDto> brani) { }
