package it.amplymus.verificato.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** titolo vuoto rifiutato. */
public class PlaylistForm {


    @NotBlank(message = "Dai un titolo alla playlist") @Size(max = 100, message = "Al massimo 100 caratteri")
    private String titolo;

    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo; }
}
