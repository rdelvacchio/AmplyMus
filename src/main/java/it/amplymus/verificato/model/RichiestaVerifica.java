package it.amplymus.verificato.model;

import it.amplymus.account.model.Utente;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Entity RichiestaVerifica.
 * Una riga esistente = richiesta IN ATTESA. Quando l'amministratore decide, la riga viene eliminata:
 *  - approvazione: utente.verificato = true, poi delete della richiesta (stessa transazione);
 *  - rifiuto: delete della richiesta, così l'utente può inviarne una nuova.
 * Il vincolo unique su utente_id impedisce a livello di DB una seconda richiesta in attesa.
 */
@Entity
@Table(name = "richiesta_verifica")
public class RichiestaVerifica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String motivazione;

    @Column(nullable = false)
    private LocalDateTime data;

    @OneToOne(optional = false)
    @JoinColumn(name = "utente_id", unique = true)
    private Utente utente;

    // --- getter / setter ---
    public Long getId() { return id; }
    public String getMotivazione() { return motivazione; }
    public void setMotivazione(String motivazione) { this.motivazione = motivazione; }
    public LocalDateTime getData() { return data; }
    public void setData(LocalDateTime data) { this.data = data; }
    public Utente getUtente() { return utente; }
    public void setUtente(Utente utente) { this.utente = utente; }
}
