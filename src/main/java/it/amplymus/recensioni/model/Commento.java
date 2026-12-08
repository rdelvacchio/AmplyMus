package it.amplymus.recensioni.model;

import it.amplymus.account.model.Utente;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Entity Commento. Sta nel package recensioni perché è parte della composizione con Recensione:
 * così Recensioni non dipende da Social (nel CMPD la freccia va solo da Social a Recensioni).
 * Scrittura, modifica ed eliminazione restano servizi di SocialService.
 */
@Entity
@Table(name = "commento")
public class Commento {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String testo;

    @Column(nullable = false)
    private LocalDateTime data;

    @ManyToOne(optional = false)
    @JoinColumn(name = "autore_id")
    private Utente autore;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recensione_id")
    private Recensione recensione;

    // --- getter / setter ---
    public Long getId() { return id; }
    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
    public LocalDateTime getData() { return data; }
    public void setData(LocalDateTime data) { this.data = data; }
    public Utente getAutore() { return autore; }
    public void setAutore(Utente autore) { this.autore = autore; }
    public Recensione getRecensione() { return recensione; }
    public void setRecensione(Recensione recensione) { this.recensione = recensione; }
}
