package it.amplymus.verificato.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** motivazione obbligatoria. */
public class RichiestaVerificaForm {


    @NotBlank(message = "Scrivi perché vuoi essere verificato") @Size(max = 1000, message = "Al massimo 1000 caratteri")
    private String motivazione;

    public String getMotivazione() { return motivazione; }
    public void setMotivazione(String motivazione) { this.motivazione = motivazione; }
}
