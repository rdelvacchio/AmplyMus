package it.amplymus.social.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** un commento vuoto viene rifiutato. */
public class CommentoForm {


    @NotBlank(message = "Il commento non può essere vuoto") @Size(max = 1000, message = "Al massimo 1000 caratteri")
    private String testo;

    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
}
