package it.amplymus.catalogo.model;

import it.amplymus.common.enums.TipoContenuto;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Artista salvato in locale (tabella artista): contiene solo l'id di Deezer. */
@Entity
@Table(name = "artista")
public class Artista extends ContenutoAPI {

    protected Artista() { }                       // richiesto da JPA

    public Artista(Long idApi) {
        super(idApi);
    }

    @Override
    public TipoContenuto getTipo() {
        return TipoContenuto.ARTISTA;
    }
}
