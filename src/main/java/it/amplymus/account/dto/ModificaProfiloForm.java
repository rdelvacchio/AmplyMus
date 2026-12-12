package it.amplymus.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Dati modificabili del profilo. nuovaPassword vuota = password invariata. */
public class ModificaProfiloForm {

    @NotBlank(message = "L'email non puo' essere vuota")
    @Email(message = RegoleAccount.MSG_EMAIL)
    @Pattern(regexp = RegoleAccount.EMAIL, message = RegoleAccount.MSG_EMAIL)
    private String email;

    @Size(max = 500, message = "La biografia puo' avere al massimo 500 caratteri")
    private String bio;

    /** Vuota = non cambiare password; altrimenti stesse regole della registrazione. */
    @Pattern(regexp = "^$|" + RegoleAccount.PASSWORD, message = RegoleAccount.MSG_PASSWORD)
    private String nuovaPassword;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getNuovaPassword() { return nuovaPassword; }
    public void setNuovaPassword(String nuovaPassword) { this.nuovaPassword = nuovaPassword; }
}
