package it.amplymus.verificato.model;

import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.model.Artista;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.catalogo.model.ContenutoAPI;
import jakarta.persistence.*;

/**
 * Associazione "preferiti" Utente-Artista/Album/Brano resa come entity in Verificato:
 * cosi' Account non deve conoscere Catalogo. Come Recensione, punta a uno solo dei tre
 * (CHECK nello schema); i vincoli unici impediscono di aggiungere due volte lo stesso elemento.
 */
@Entity
@Table(name = "preferito")
public class Preferito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "utente_id")
    private Utente utente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artista_id")
    private Artista artista;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "album_id")
    private Album album;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brano_id")
    private Brano brano;

    protected Preferito() { }                       // richiesto da JPA

    public Preferito(Utente utente, ContenutoAPI contenuto) {
        this.utente = utente;
        setContenuto(contenuto);
    }

    public ContenutoAPI getContenuto() {
        if (artista != null) return artista;
        if (album != null) return album;
        return brano;
    }

    public void setContenuto(ContenutoAPI contenuto) {
        this.artista = contenuto instanceof Artista a ? a : null;
        this.album = contenuto instanceof Album a ? a : null;
        this.brano = contenuto instanceof Brano b ? b : null;
    }

    public Long getId() { return id; }
    public Utente getUtente() { return utente; }
    public void setUtente(Utente utente) { this.utente = utente; }
    public Artista getArtista() { return artista; }
    public Album getAlbum() { return album; }
    public Brano getBrano() { return brano; }
}
