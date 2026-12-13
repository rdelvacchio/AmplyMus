package it.amplymus.verificato.model;

import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.model.Brano;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/** Entity Playlist: raccolta ordinata di brani creata da un utente verificato. */
@Entity
@Table(name = "playlist")
public class Playlist {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String titolo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "autore_id")
    private Utente autore;

    /** Aggregazione "contiene" Playlist-Brano. */
    @ManyToMany
    @JoinTable(name = "playlist_brano",
            joinColumns = @JoinColumn(name = "playlist_id"),
            inverseJoinColumns = @JoinColumn(name = "brano_id"))
    @OrderColumn(name = "posizione")
    private List<Brano> brani = new ArrayList<>();

    // --- getter / setter ---
    public Long getId() { return id; }
    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo; }
    public Utente getAutore() { return autore; }
    public void setAutore(Utente autore) { this.autore = autore; }
    public List<Brano> getBrani() { return brani; }
    public void setBrani(List<Brano> brani) { this.brani = brani; }
}
