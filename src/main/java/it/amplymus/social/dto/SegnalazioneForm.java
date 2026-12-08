package it.amplymus.social.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** motivo obbligatorio. */
public class SegnalazioneForm {


    @NotBlank @Size(max = 500)
    private String motivo;

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
}
