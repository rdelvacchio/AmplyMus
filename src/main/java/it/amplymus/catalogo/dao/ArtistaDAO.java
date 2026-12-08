package it.amplymus.catalogo.dao;

import it.amplymus.catalogo.model.Artista;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * DAO di Artista. La chiave e' l'id di Deezer (Long): findById(idApi), existsById(idApi), save(...)
 * sono gia' forniti da JpaRepository, non serve scrivere altro.
 */
public interface ArtistaDAO extends JpaRepository<Artista, Long> {
}
