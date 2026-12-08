package it.amplymus.verificato.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** titolo vuoto rifiutato. */
public class PlaylistForm {


    @NotBlank @Size(max = 100)
    private String titolo;

    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo; }
}
