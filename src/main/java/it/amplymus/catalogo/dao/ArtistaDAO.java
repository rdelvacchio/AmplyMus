package it.amplymus.catalogo.dao;

import it.amplymus.catalogo.model.Artista;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * DAO di Artista. La chiave e' l'id del catalogo esterno (Long): findById, existsById, save...
 * sono gia' forniti da JpaRepository.
 */
public interface ArtistaDAO extends JpaRepository<Artista, Long> {

    /**
     * Elimina i contenuti che non sono piu' usati da niente (nessuna recensione, nessun preferito).
     * flushAutomatically: prima scrive nel database le eliminazioni gia' fatte nella transazione.
     * @return quanti contenuti sono stati eliminati
     * @post nessun artista rimasto e' inutilizzato
     */
    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            delete from artista c
            where not exists (select 1 from recensione r where r.artista_id = c.id_api)
              and not exists (select 1 from preferito p where p.artista_id = c.id_api)
            """)
    int eliminaInutilizzati();
}
