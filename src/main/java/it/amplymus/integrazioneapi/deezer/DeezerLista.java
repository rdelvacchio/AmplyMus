package it.amplymus.integrazioneapi.deezer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Le liste di Deezer hanno sempre la forma {"data": [...], "total": N}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DeezerLista<T>(List<T> data, Integer total, DeezerErrore error) {

    public List<T> elementi() {
        return data == null ? List.of() : data;
    }
}
