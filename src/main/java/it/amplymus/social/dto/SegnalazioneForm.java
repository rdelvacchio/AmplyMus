package it.amplymus.social.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** motivo obbligatorio. */
public class SegnalazioneForm {


    @NotBlank(message = "Scrivi il motivo della segnalazione") @Size(max = 500, message = "Al massimo 500 caratteri")
    private String motivo;

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
}
