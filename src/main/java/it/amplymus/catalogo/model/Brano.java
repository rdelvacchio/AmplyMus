package it.amplymus.catalogo.model;

import it.amplymus.common.enums.TipoContenuto;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Brano salvato in locale (tabella brano): contiene solo l'id di Deezer. */
@Entity
@Table(name = "brano")
public class Brano extends ContenutoAPI {

    protected Brano() { }                       // richiesto da JPA

    public Brano(Long idApi) {
        super(idApi);
    }

    @Override
    public TipoContenuto getTipo() {
        return TipoContenuto.BRANO;
    }
}
