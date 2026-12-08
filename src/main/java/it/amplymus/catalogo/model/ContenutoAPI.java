package it.amplymus.catalogo.model;

import it.amplymus.common.enums.TipoContenuto;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.util.Objects;

/**
 * Superclasse astratta di Artista, Album e Brano.
 * E' una @MappedSuperclass: NON ha una tabella sua, serve solo a non ripetere il codice comune.
 * Ognuna delle tre sottoclassi ha la sua tabella (artista, album, brano) con la sola colonna id_api.
 *
 * La chiave primaria e' direttamente l'id di Deezer: niente id interno e niente titolo salvato,
 * tutto il resto (titolo, immagine...) si chiede a Deezer tramite idApi.
 * Una riga si crea solo quando il contenuto viene recensito, messo nei preferiti o in una playlist
 * (CatalogoService.ottieniOCrea).
 */
@MappedSuperclass
public abstract class ContenutoAPI {

    /** Id di Deezer. Assegnato da noi (niente @GeneratedValue). */
    @Id
    @Column(name = "id_api")
    private Long idApi;

    protected ContenutoAPI() { }                 // richiesto da JPA

    protected ContenutoAPI(Long idApi) {
        this.idApi = idApi;
    }

    /** ARTISTA, ALBUM o BRANO: ogni sottoclasse dice cosa e'. */
    public abstract TipoContenuto getTipo();

    public Long getIdApi() { return idApi; }

    // equals/hashCode sull'id: due oggetti con lo stesso id Deezer e lo stesso tipo sono lo stesso contenuto
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return idApi != null && idApi.equals(((ContenutoAPI) o).idApi);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), idApi);
    }
}
