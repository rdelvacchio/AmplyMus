package it.amplymus.integrazioneapi.deezer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Deezer NON usa gli status HTTP per gli errori: risponde 200 con {"error": {"type", "message", "code"}}.
 * Codici utili: 800 = "no data" (id inesistente), 4 = quota superata, 700 = servizio occupato.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DeezerErrore(String type, String message, int code) {

    public static final int NESSUN_DATO = 800;
}
