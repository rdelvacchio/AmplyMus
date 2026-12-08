package it.amplymus.social.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** un commento vuoto viene rifiutato. */
public class CommentoForm {


    @NotBlank @Size(max = 1000)
    private String testo;

    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
}
