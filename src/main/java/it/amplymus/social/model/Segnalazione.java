package it.amplymus.social.model;

import it.amplymus.account.model.Utente;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Entity Segnalazione: riguarda una recensione OPPURE un commento (uno dei due è null;
 * nello schema SQL aggiungere un CHECK). Le FK hanno ON DELETE CASCADE, così eliminando il
 * contenuto segnalato sparisce anche la segnalazione.
 */
@Entity
@Table(name = "segnalazione")
public class Segnalazione {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String motivo;

    @Column(nullable = false)
    private LocalDateTime data;

    @ManyToOne(optional = false)
    @JoinColumn(name = "autore_id")
    private Utente autore;

    @ManyToOne
    @JoinColumn(name = "recensione_id")
    private Recensione recensione;

    @ManyToOne
    @JoinColumn(name = "commento_id")
    private Commento commento;

    // --- getter / setter ---
    public Long getId() { return id; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public LocalDateTime getData() { return data; }
    public void setData(LocalDateTime data) { this.data = data; }
    public Utente getAutore() { return autore; }
    public void setAutore(Utente autore) { this.autore = autore; }
    public Recensione getRecensione() { return recensione; }
    public void setRecensione(Recensione recensione) { this.recensione = recensione; }
    public Commento getCommento() { return commento; }
    public void setCommento(Commento commento) { this.commento = commento; }
}
