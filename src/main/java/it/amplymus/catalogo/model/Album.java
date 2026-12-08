package it.amplymus.catalogo.model;

import it.amplymus.common.enums.TipoContenuto;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Album salvato in locale (tabella album): contiene solo l'id di Deezer. */
@Entity
@Table(name = "album")
public class Album extends ContenutoAPI {

    protected Album() { }                       // richiesto da JPA

    public Album(Long idApi) {
        super(idApi);
    }

    @Override
    public TipoContenuto getTipo() {
        return TipoContenuto.ALBUM;
    }
}
