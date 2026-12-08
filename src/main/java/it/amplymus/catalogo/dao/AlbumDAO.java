package it.amplymus.catalogo.dao;

import it.amplymus.catalogo.model.Album;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * DAO di Album. La chiave e' l'id di Deezer (Long): findById(idApi), existsById(idApi), save(...)
 * sono gia' forniti da JpaRepository, non serve scrivere altro.
 */
public interface AlbumDAO extends JpaRepository<Album, Long> {
}
