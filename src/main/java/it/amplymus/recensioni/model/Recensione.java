package it.amplymus.recensioni.model;

import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.model.Artista;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.catalogo.model.ContenutoAPI;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Entity Recensione.
 * Riguarda UNO SOLO tra artista, album e brano: le tre colonne sono facoltative e lo schema SQL
 * ha un CHECK "esattamente una". Dall'esterno si usano getContenuto()/setContenuto(), che
 * nascondono le tre colonne. I vincoli unici (autore, artista/album/brano) realizzano
 * "una sola recensione per elemento".
 */
@Entity
@Table(name = "recensione")
public class Recensione {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String titolo;

    @Column(nullable = false, length = 2000)
    private String testo;

    /** Da 1 a 5, controllato anche con @Min/@Max nel form e con CHECK nello schema SQL. */
    @Column(nullable = false)
    private int valutazione;

    @Column(nullable = false)
    private LocalDateTime data;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "autore_id")
    private Utente autore;

    // --- "riguarda": esattamente uno dei tre e' valorizzato ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artista_id")
    private Artista artista;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "album_id")
    private Album album;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brano_id")
    private Brano brano;

    /** Composizione "contiene": eliminando la recensione spariscono i commenti. */
    @OneToMany(mappedBy = "recensione", cascade = CascadeType.REMOVE, orphanRemoval = true)
    @OrderBy("data asc")
    private List<Commento> commenti = new ArrayList<>();

    /** Associazione "like" Utente-Recensione. */
    @ManyToMany
    @JoinTable(name = "like_recensione",
            joinColumns = @JoinColumn(name = "recensione_id"),
            inverseJoinColumns = @JoinColumn(name = "utente_id"))
    private Set<Utente> like = new HashSet<>();

    /** Il contenuto recensito, qualunque sia il tipo. */
    public ContenutoAPI getContenuto() {
        if (artista != null) return artista;
        if (album != null) return album;
        return brano;
    }

    /** Imposta il contenuto nella colonna giusta e azzera le altre due. */
    public void setContenuto(ContenutoAPI contenuto) {
        this.artista = contenuto instanceof Artista a ? a : null;
        this.album = contenuto instanceof Album a ? a : null;
        this.brano = contenuto instanceof Brano b ? b : null;
    }

    // --- getter / setter ---
    public Long getId() { return id; }
    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo; }
    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
    public int getValutazione() { return valutazione; }
    public void setValutazione(int valutazione) { this.valutazione = valutazione; }
    public LocalDateTime getData() { return data; }
    public void setData(LocalDateTime data) { this.data = data; }
    public Utente getAutore() { return autore; }
    public void setAutore(Utente autore) { this.autore = autore; }
    public Artista getArtista() { return artista; }
    public Album getAlbum() { return album; }
    public Brano getBrano() { return brano; }
    public List<Commento> getCommenti() { return commenti; }
    public Set<Utente> getLike() { return like; }
}
