package it.amplymus.recensioni.dao;

import it.amplymus.account.dao.UtenteDAO;
import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.dao.AlbumDAO;
import it.amplymus.catalogo.dao.BranoDAO;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import it.amplymus.verificato.dao.PlaylistDAO;
import it.amplymus.verificato.dao.PreferitoDAO;
import it.amplymus.verificato.model.Playlist;
import it.amplymus.verificato.model.Preferito;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static it.amplymus.account.dao.UtenteDAOTest.nuovo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Recensioni, commenti, like, preferiti e playlist sullo schema vero (H2 + Flyway V1). */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
class RecensioneDAOTest {

    @Autowired private UtenteDAO utenteDAO;
    @Autowired private AlbumDAO albumDAO;
    @Autowired private BranoDAO branoDAO;
    @Autowired private RecensioneDAO recensioneDAO;
    @Autowired private CommentoDAO commentoDAO;
    @Autowired private PreferitoDAO preferitoDAO;
    @Autowired private PlaylistDAO playlistDAO;

    private Utente luca;
    private Album rumours;

    @BeforeEach
    void dati() {
        luca = utenteDAO.save(nuovo("luca"));
        rumours = albumDAO.save(new Album(6237061L));      // id Deezer come chiave
    }

    private Recensione recensione(Utente autore, int voto) {
        Recensione r = new Recensione();
        r.setTitolo("Titolo");
        r.setTesto("Testo");
        r.setValutazione(voto);
        r.setData(LocalDateTime.now());
        r.setAutore(autore);
        r.setContenuto(rumours);
        return r;
    }

    @Test
    void recensioneDiUnAlbum() {
        recensioneDAO.saveAndFlush(recensione(luca, 5));
        var lista = recensioneDAO.findByAlbumIdApiOrderByDataDesc(6237061L);
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).getContenuto().getTipo()).isEqualTo(TipoContenuto.ALBUM);
        assertThat(recensioneDAO.existsByAutoreUsernameAndAlbumIdApi("luca", 6237061L)).isTrue();
        assertThat(recensioneDAO.findByBranoIdApiOrderByDataDesc(6237061L)).isEmpty();
    }

    @Test
    void unaSolaRecensionePerElemento() {
        recensioneDAO.saveAndFlush(recensione(luca, 5));
        assertThatThrownBy(() -> recensioneDAO.saveAndFlush(recensione(luca, 3)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void valutazioneFuoriScalaRifiutata() {
        assertThatThrownBy(() -> recensioneDAO.saveAndFlush(recensione(luca, 6)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void likeCommentiEStatistiche() {
        Utente sara = utenteDAO.save(nuovo("sara"));
        Recensione r = recensioneDAO.save(recensione(luca, 4));
        r.getLike().add(sara);
        Commento c = new Commento();
        c.setTesto("Bella!");
        c.setData(LocalDateTime.now());
        c.setAutore(sara);
        c.setRecensione(r);
        commentoDAO.saveAndFlush(c);

        assertThat(recensioneDAO.contaLike(r.getId())).isEqualTo(1);
        assertThat(recensioneDAO.haMessoLike(r.getId(), "sara")).isTrue();
        assertThat(commentoDAO.countByRecensioneId(r.getId())).isEqualTo(1);
        assertThat(recensioneDAO.contaLikeRicevuti("luca")).isEqualTo(1);
        assertThat(recensioneDAO.contaCommentiRicevuti("luca")).isEqualTo(1);
        assertThat(recensioneDAO.findCasuali(5)).hasSize(1);
    }

    @Test
    void preferitoNonDuplicato() {
        preferitoDAO.saveAndFlush(new Preferito(luca, rumours));
        assertThat(preferitoDAO.existsByUtenteUsernameAndAlbumIdApi("luca", 6237061L)).isTrue();
        assertThatThrownBy(() -> preferitoDAO.saveAndFlush(new Preferito(luca, rumours)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void playlistOrdinata() {
        Brano dreams = branoDAO.save(new Brano(63480987L));
        Brano chain = branoDAO.save(new Brano(63480992L));
        Playlist p = new Playlist();
        p.setTitolo("Classici");
        p.setAutore(luca);
        p.getBrani().add(chain);
        p.getBrani().add(dreams);
        playlistDAO.saveAndFlush(p);

        Playlist letta = playlistDAO.findByAutoreUsernameOrderByTitolo("luca").get(0);
        assertThat(letta.getBrani()).extracting(Brano::getIdApi).containsExactly(63480992L, 63480987L);
    }
}
