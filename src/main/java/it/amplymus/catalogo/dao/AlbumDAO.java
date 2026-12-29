package it.amplymus.catalogo.dao;

import it.amplymus.catalogo.model.Album;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * DAO di Album. La chiave e' l'id del catalogo esterno (Long): findById, existsById, save...
 * sono gia' forniti da JpaRepository.
 */
public interface AlbumDAO extends JpaRepository<Album, Long> {

    /**
     * Elimina i contenuti che non sono piu' usati da niente (nessuna recensione, nessun preferito).
     * flushAutomatically: prima scrive nel database le eliminazioni gia' fatte nella transazione.
     * @return quanti contenuti sono stati eliminati
     * @post nessun album rimasto e' inutilizzato
     */
    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            delete from album c
            where not exists (select 1 from recensione r where r.album_id = c.id_api)
              and not exists (select 1 from preferito p where p.album_id = c.id_api)
            """)
    int eliminaInutilizzati();
}
