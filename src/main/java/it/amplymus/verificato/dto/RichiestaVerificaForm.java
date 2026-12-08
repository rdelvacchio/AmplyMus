package it.amplymus.verificato.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** motivazione obbligatoria. */
public class RichiestaVerificaForm {


    @NotBlank @Size(max = 1000)
    private String motivazione;

    public String getMotivazione() { return motivazione; }
    public void setMotivazione(String motivazione) { this.motivazione = motivazione; }
}
