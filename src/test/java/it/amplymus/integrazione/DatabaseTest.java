package it.amplymus.integrazione;

import it.amplymus.account.dao.UtenteDAO;
import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.dao.AlbumDAO;
import it.amplymus.catalogo.dao.ArtistaDAO;
import it.amplymus.catalogo.dao.BranoDAO;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.model.Artista;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.recensioni.dao.CommentoDAO;
import it.amplymus.recensioni.dao.RecensioneDAO;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import it.amplymus.social.dao.SegnalazioneDAO;
import it.amplymus.social.model.Segnalazione;
import it.amplymus.verificato.dao.PlaylistDAO;
import it.amplymus.verificato.dao.PreferitoDAO;
import it.amplymus.verificato.dao.RichiestaVerificaDAO;
import it.amplymus.verificato.model.Playlist;
import it.amplymus.verificato.model.Preferito;
import it.amplymus.verificato.model.RichiestaVerifica;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static it.amplymus.account.dao.UtenteDAOTest.nuovo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Integrazione DAO + schema (H2 + Flyway): query scritte a mano, vincoli e cancellazioni a cascata. */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
class DatabaseTest {

    @Autowired UtenteDAO utenteDAO;
    @Autowired ArtistaDAO artistaDAO;
    @Autowired AlbumDAO albumDAO;
    @Autowired BranoDAO branoDAO;
    @Autowired RecensioneDAO recensioneDAO;
    @Autowired CommentoDAO commentoDAO;
    @Autowired SegnalazioneDAO segnalazioneDAO;
    @Autowired RichiestaVerificaDAO richiestaDAO;
    @Autowired PreferitoDAO preferitoDAO;
    @Autowired PlaylistDAO playlistDAO;
    @Autowired EntityManager em;

    private Utente luca;
    private Utente sara;
    private Album ram;

    @BeforeEach
    void dati() {
        luca = utenteDAO.save(nuovo("luca"));
        sara = utenteDAO.save(nuovo("sara"));
        ram = albumDAO.save(new Album(6575789L));
    }

    private Recensione recensione(Utente autore, LocalDateTime data) {
        Recensione r = new Recensione();
        r.setTitolo("Titolo");
        r.setTesto("Testo");
        r.setValutazione(4);
        r.setData(data);
        r.setAutore(autore);
        r.setContenuto(ram);
        return recensioneDAO.save(r);
    }

    private Commento commento(Utente autore, Recensione r, LocalDateTime data) {
        Commento c = new Commento();
        c.setTesto("Commento");
        c.setData(data);
        c.setAutore(autore);
        c.setRecensione(r);
        return commentoDAO.save(c);
    }

    private void svuotaCache() {
        em.flush();
        em.clear();
    }

    // ---------------------------------------------------------------- utenti

    @Test
    void segue() {
        luca.getSeguiti().add(sara);
        utenteDAO.saveAndFlush(luca);
        assertThat(utenteDAO.segue("luca", "sara")).isTrue();
        assertThat(utenteDAO.segue("sara", "luca")).isFalse();
        assertThat(utenteDAO.contaFollower(sara.getId())).isEqualTo(1);
        assertThat(utenteDAO.contaSeguiti(sara.getId())).isZero();
    }

    @Test
    void seguiSeStesso() {
        luca.getSeguiti().add(luca);
        assertThatThrownBy(() -> utenteDAO.saveAndFlush(luca)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void adminVerificato() {
        Utente u = nuovo("admin");
        u.setAmministratore(true);
        u.setVerificato(true);
        assertThatThrownBy(() -> utenteDAO.saveAndFlush(u)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void usernameMaiuscolo() {
        assertThatThrownBy(() -> utenteDAO.saveAndFlush(nuovo("Mario"))).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void emailDuplicata() {
        Utente u = nuovo("luca2");
        u.setEmail("luca@example.com");
        assertThatThrownBy(() -> utenteDAO.saveAndFlush(u)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void eliminaUtenteACascata() {
        Recensione r = recensione(luca, LocalDateTime.now());
        commento(sara, r, LocalDateTime.now());
        RichiestaVerifica rv = new RichiestaVerifica();
        rv.setUtente(luca);
        rv.setMotivazione("Motivo");
        rv.setData(LocalDateTime.now());
        richiestaDAO.save(rv);
        svuotaCache();

        utenteDAO.eliminaPerId(luca.getId());
        svuotaCache();

        assertThat(utenteDAO.findByUsername("luca")).isEmpty();
        assertThat(recensioneDAO.count()).isZero();
        assertThat(commentoDAO.count()).isZero();
        assertThat(richiestaDAO.count()).isZero();
        assertThat(utenteDAO.findByUsername("sara")).isPresent();
    }

    // ---------------------------------------------------------------- recensioni e commenti

    @Test
    void recensioniDeiSeguiti() {
        Album rumours = albumDAO.save(new Album(6237061L));
        recensione(luca, LocalDateTime.now().minusDays(2));
        Recensione nuova = new Recensione();
        nuova.setTitolo("T");
        nuova.setTesto("T");
        nuova.setValutazione(3);
        nuova.setData(LocalDateTime.now());
        nuova.setAutore(luca);
        nuova.setContenuto(rumours);
        recensioneDAO.save(nuova);
        recensione(sara, LocalDateTime.now().minusDays(1));

        List<Recensione> prima = recensioneDAO.findByAutoreInOrderByDataDesc(List.of(luca), PageRequest.of(0, 1));
        List<Recensione> seconda = recensioneDAO.findByAutoreInOrderByDataDesc(List.of(luca), PageRequest.of(1, 1));
        assertThat(prima).extracting(Recensione::getId).containsExactly(nuova.getId());
        assertThat(seconda).hasSize(1);
        assertThat(recensioneDAO.countByAutoreUsername("luca")).isEqualTo(2);
        assertThat(recensioneDAO.findByAutoreUsernameOrderByDataDesc("luca").get(0).getId()).isEqualTo(nuova.getId());
    }

    @Test
    void conAutore() {
        Recensione r = recensione(luca, LocalDateTime.now());
        svuotaCache();
        assertThat(recensioneDAO.findConAutore(r.getId())).get()
                .extracting(x -> x.getAutore().getUsername()).isEqualTo("luca");
        assertThat(recensioneDAO.findConAutore(999L)).isEmpty();
    }

    @Test
    void recensioneSenzaContenuto() {
        Recensione r = recensione(luca, LocalDateTime.now());
        r.setContenuto(null);
        assertThatThrownBy(() -> recensioneDAO.saveAndFlush(r)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void titoloSoloSpazi() {
        Recensione r = recensione(luca, LocalDateTime.now());
        r.setTitolo("   ");
        assertThatThrownBy(() -> recensioneDAO.saveAndFlush(r)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void commentiInOrdine() {
        Recensione r = recensione(luca, LocalDateTime.now());
        Commento secondo = commento(sara, r, LocalDateTime.now());
        Commento primo = commento(luca, r, LocalDateTime.now().minusHours(1));
        assertThat(commentoDAO.findByRecensioneIdOrderByDataAsc(r.getId()))
                .extracting(Commento::getId).containsExactly(primo.getId(), secondo.getId());
    }

    @Test
    void eliminaRecensioneACascata() {
        Recensione r = recensione(luca, LocalDateTime.now());
        Commento c = commento(sara, r, LocalDateTime.now());
        Segnalazione s = new Segnalazione();
        s.setMotivo("Spam");
        s.setData(LocalDateTime.now());
        s.setAutore(sara);
        s.setCommento(c);
        segnalazioneDAO.save(s);
        svuotaCache();

        recensioneDAO.deleteById(r.getId());
        svuotaCache();
        assertThat(commentoDAO.count()).isZero();
        assertThat(segnalazioneDAO.count()).isZero();
    }

    // ---------------------------------------------------------------- segnalazioni e richieste

    @Test
    void segnalazioniRecenti() {
        Recensione r = recensione(luca, LocalDateTime.now());
        Segnalazione vecchia = segnala(r, LocalDateTime.now().minusDays(1));
        Segnalazione nuova = segnala(r, LocalDateTime.now());
        assertThat(segnalazioneDAO.findAllByOrderByDataDesc())
                .extracting(Segnalazione::getId).containsExactly(nuova.getId(), vecchia.getId());
    }

    @Test
    void segnalazioneSenzaOggetto() {
        Segnalazione s = new Segnalazione();
        s.setMotivo("Spam");
        s.setData(LocalDateTime.now());
        s.setAutore(sara);
        assertThatThrownBy(() -> segnalazioneDAO.saveAndFlush(s)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private Segnalazione segnala(Recensione r, LocalDateTime data) {
        Segnalazione s = new Segnalazione();
        s.setMotivo("Spam");
        s.setData(data);
        s.setAutore(sara);
        s.setRecensione(r);
        return segnalazioneDAO.save(s);
    }

    @Test
    void richiesteInOrdine() {
        RichiestaVerifica seconda = richiesta(sara, LocalDateTime.now());
        RichiestaVerifica prima = richiesta(luca, LocalDateTime.now().minusDays(1));
        assertThat(richiestaDAO.findAllByOrderByDataAsc())
                .extracting(RichiestaVerifica::getId).containsExactly(prima.getId(), seconda.getId());
        assertThat(richiestaDAO.existsByUtenteUsername("luca")).isTrue();
        assertThat(richiestaDAO.existsByUtenteUsername("nessuno")).isFalse();
    }

    @Test
    void unaRichiestaPerUtente() {
        richiesta(luca, LocalDateTime.now());
        assertThatThrownBy(() -> richiestaDAO.saveAndFlush(nuovaRichiesta(luca, LocalDateTime.now())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private RichiestaVerifica nuovaRichiesta(Utente u, LocalDateTime data) {
        RichiestaVerifica r = new RichiestaVerifica();
        r.setUtente(u);
        r.setMotivazione("Motivo");
        r.setData(data);
        return r;
    }

    private RichiestaVerifica richiesta(Utente u, LocalDateTime data) {
        return richiestaDAO.saveAndFlush(nuovaRichiesta(u, data));
    }

    // ---------------------------------------------------------------- preferiti e catalogo

    @Test
    void preferitiPerTipo() {
        Artista daft = artistaDAO.save(new Artista(27L));
        Brano lucky = branoDAO.save(new Brano(67238735L));
        preferitoDAO.save(new Preferito(luca, daft));
        preferitoDAO.save(new Preferito(luca, lucky));
        preferitoDAO.saveAndFlush(new Preferito(luca, ram));

        assertThat(preferitoDAO.findByUtenteUsername("luca")).hasSize(3);
        assertThat(preferitoDAO.existsByUtenteUsernameAndArtistaIdApi("luca", 27L)).isTrue();
        assertThat(preferitoDAO.existsByUtenteUsernameAndBranoIdApi("luca", 67238735L)).isTrue();
        assertThat(preferitoDAO.findByUtenteUsernameAndArtistaIdApi("luca", 27L)).isPresent();
        assertThat(preferitoDAO.findByUtenteUsernameAndAlbumIdApi("luca", 6575789L)).isPresent();
        assertThat(preferitoDAO.findByUtenteUsernameAndBranoIdApi("sara", 67238735L)).isEmpty();
    }

    @Test
    void eliminaInutilizzati() {
        Artista usato = artistaDAO.save(new Artista(27L));
        artistaDAO.save(new Artista(1L));
        Brano inPlaylist = branoDAO.save(new Brano(67238735L));
        branoDAO.save(new Brano(2L));
        albumDAO.save(new Album(3L));
        recensione(luca, LocalDateTime.now());                   // usa ram
        preferitoDAO.save(new Preferito(sara, usato));
        Playlist p = new Playlist();
        p.setTitolo("Estate");
        p.setAutore(sara);
        p.getBrani().add(inPlaylist);
        playlistDAO.save(p);

        assertThat(artistaDAO.eliminaInutilizzati()).isEqualTo(1);
        assertThat(albumDAO.eliminaInutilizzati()).isEqualTo(1);
        assertThat(branoDAO.eliminaInutilizzati()).isEqualTo(1);
        svuotaCache();
        assertThat(artistaDAO.findAll()).extracting(Artista::getIdApi).containsExactly(27L);
        assertThat(albumDAO.findAll()).extracting(Album::getIdApi).containsExactly(6575789L);
        assertThat(branoDAO.findAll()).extracting(Brano::getIdApi).containsExactly(67238735L);
    }
}
