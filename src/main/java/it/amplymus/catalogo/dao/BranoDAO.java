package it.amplymus.catalogo.dao;

import it.amplymus.catalogo.model.Brano;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * DAO di Brano. La chiave e' l'id del catalogo esterno (Long): findById, existsById, save...
 * sono gia' forniti da JpaRepository.
 */
public interface BranoDAO extends JpaRepository<Brano, Long> {

    /**
     * Elimina i contenuti che non sono piu' usati da niente (nessuna recensione, nessun preferito, nessuna playlist).
     * flushAutomatically: prima scrive nel database le eliminazioni gia' fatte nella transazione.
     * @return quanti contenuti sono stati eliminati
     * @post nessun brano rimasto e' inutilizzato
     */
    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            delete from brano c
            where not exists (select 1 from recensione r where r.brano_id = c.id_api)
              and not exists (select 1 from preferito p where p.brano_id = c.id_api)
              and not exists (select 1 from playlist_brano pb where pb.brano_id = c.id_api)
            """)
    int eliminaInutilizzati();
}
