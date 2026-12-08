package it.amplymus.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Dati inviati dalla pagina di registrazione. I vincoli sono controllati da @Valid nel controller. */
public class RegistrazioneForm {

    @NotBlank(message = "Scegli uno username")
    @Pattern(regexp = RegoleAccount.USERNAME, message = RegoleAccount.MSG_USERNAME)
    private String username;

    @NotBlank(message = "Inserisci la tua email")
    @Email(message = RegoleAccount.MSG_EMAIL)
    @Pattern(regexp = RegoleAccount.EMAIL, message = RegoleAccount.MSG_EMAIL)
    private String email;

    @NotBlank(message = "Scegli una password")
    @Pattern(regexp = RegoleAccount.PASSWORD, message = RegoleAccount.MSG_PASSWORD)
    private String password;

    @NotBlank(message = "Ripeti la password")
    private String confermaPassword;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfermaPassword() { return confermaPassword; }
    public void setConfermaPassword(String confermaPassword) { this.confermaPassword = confermaPassword; }
}
