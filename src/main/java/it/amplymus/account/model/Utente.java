package it.amplymus.account.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

/** Entity Utente. Ruoli: amministratore / verificato come boolean, tradotti in authority da UtenteDetailsService. */
@Entity
@Table(name = "utente")
public class Utente {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    /** Hash BCrypt, mai la password in chiaro. */
    @Column(nullable = false)
    private String password;

    @Column(length = 500)
    private String bio;

    private String immagine;

    @Column(nullable = false)
    private boolean amministratore;

    @Column(nullable = false)
    private boolean verificato;

    /** Associazione riflessiva "segue": utenti che QUESTO utente segue. */
    @ManyToMany
    @JoinTable(name = "follow",
            joinColumns = @JoinColumn(name = "follower_id"),
            inverseJoinColumns = @JoinColumn(name = "seguito_id"))
    private Set<Utente> seguiti = new HashSet<>();

    // --- getter / setter ---
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getImmagine() { return immagine; }
    public void setImmagine(String immagine) { this.immagine = immagine; }
    public boolean isAmministratore() { return amministratore; }
    public void setAmministratore(boolean amministratore) { this.amministratore = amministratore; }
    public boolean isVerificato() { return verificato; }
    public void setVerificato(boolean verificato) { this.verificato = verificato; }
    public Set<Utente> getSeguiti() { return seguiti; }
    public void setSeguiti(Set<Utente> seguiti) { this.seguiti = seguiti; }
}
