package it.amplymus.servizi;

import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.moderazione.service.ModerazioneService;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.SegnalazioneForm;
import it.amplymus.social.service.SocialService;
import it.amplymus.verificato.dto.PlaylistForm;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
import it.amplymus.verificato.service.VerificatoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Test dei service sul database H2 (stesse migrazioni di produzione).
 * Il catalogo esterno e' sostituito da un finto IntegrazioneAPIService: nessuna chiamata di rete.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ServiziTest {

    @MockitoBean IntegrazioneAPIService catalogoEsterno;

    @Autowired AccountService accountService;
    @Autowired RecensioniService recensioniService;
    @Autowired SocialService socialService;
    @Autowired VerificatoService verificatoService;
    @Autowired ModerazioneService moderazioneService;
    @Autowired it.amplymus.catalogo.dao.AlbumDAO albumDAO;
    @Autowired it.amplymus.catalogo.dao.BranoDAO branoDAO;

    @BeforeEach
    void prepara() {
        when(catalogoEsterno.recuperaInfoAlbum(anyString())).thenAnswer(i -> new AlbumDto(i.getArgument(0), "Rumours",
                "https://img/rumours.jpg", "169", "Fleetwood Mac", List.of("Rock"), List.of()));
        when(catalogoEsterno.recuperaInfoBrano(anyString())).thenAnswer(i -> new BranoDto(i.getArgument(0), "Dreams",
                "169", "Fleetwood Mac", "6237061", "Rumours", "https://img/rumours.jpg", 257, null, List.of()));
        registra("anna");
        registra("bruno");
    }

    private void registra(String username) {
        RegistrazioneForm f = new RegistrazioneForm();
        f.setUsername(username);
        f.setEmail(username + "@gmail.com");
        f.setPassword("Segreta!2026");
        f.setConfermaPassword("Segreta!2026");
        accountService.registra(f);
    }

    private static RecensioneForm recensione(int voto) {
        RecensioneForm f = new RecensioneForm();
        f.setTitolo("Un classico");
        f.setTesto("Lo riascolto sempre volentieri.");
        f.setValutazione(voto);
        return f;
    }

    private Long recensioneDiAnna() {
        return recensioniService.scriviRecensione("anna", TipoContenuto.ALBUM, "6237061", recensione(5));
    }

    private void rendiVerificato(String username) {
        accountService.impostaVerificato(accountService.trovaPerUsername(username).id(), true);
    }

    // ------------------------------------------------------------------ recensioni

    @Test
    void scrivoUnaRecensioneEComparenellaScheda() {
        recensioneDiAnna();
        List<RecensioneDto> lista = recensioniService.consultaRecensioni(TipoContenuto.ALBUM, "6237061", null);
        assertEquals(1, lista.size());
        assertEquals("Rumours", lista.get(0).contenuto().titolo());
        assertEquals("Fleetwood Mac", lista.get(0).contenuto().nomeArtista());
    }

    @Test
    void unaSolaRecensionePerContenuto() {
        recensioneDiAnna();
        assertThrows(OperazioneNonConsentitaException.class, this::recensioneDiAnna);
    }

    @Test
    void soloLAutoreModificaOElimina() {
        Long id = recensioneDiAnna();
        assertThrows(OperazioneNonConsentitaException.class, () -> recensioniService.modificaRecensione("bruno", id, recensione(1)));
        assertThrows(OperazioneNonConsentitaException.class, () -> recensioniService.eliminaRecensione("bruno", id));
        recensioniService.modificaRecensione("anna", id, recensione(3));
        assertEquals(3, recensioniService.trovaPerId(id, null).valutazione());
        recensioniService.eliminaRecensione("anna", id);
        assertTrue(recensioniService.recensioniDiUtente("anna", null).isEmpty());
    }

    @Test
    void eliminandoLUltimoRiferimentoSparisceAncheIlContenuto() {
        rendiVerificato("anna");
        Long id = recensioneDiAnna();
        verificatoService.aggiungiPreferito("anna", TipoContenuto.ALBUM, "6237061");
        assertTrue(albumDAO.existsById(6237061L));

        recensioniService.eliminaRecensione("anna", id);
        assertTrue(albumDAO.existsById(6237061L));              // lo usa ancora il preferito

        verificatoService.rimuoviPreferito("anna", TipoContenuto.ALBUM, "6237061");
        assertFalse(albumDAO.existsById(6237061L));             // non lo usa piu' nessuno: eliminato
    }

    @Test
    void eliminandoUnaPlaylistSparisconoIBraniNonUsati() {
        rendiVerificato("anna");
        PlaylistForm f = new PlaylistForm();
        f.setTitolo("Viaggio");
        Long idPlaylist = verificatoService.creaPlaylist("anna", f);
        verificatoService.aggiungiBrano("anna", idPlaylist, "63480987");
        assertTrue(branoDAO.existsById(63480987L));
        verificatoService.eliminaPlaylist("anna", idPlaylist);
        assertFalse(branoDAO.existsById(63480987L));
    }

    @Test
    void eliminandoLAccountSparisconoISuoiContenuti() {
        recensioneDiAnna();
        accountService.eliminaAccount("anna");
        assertFalse(albumDAO.existsById(6237061L));
    }

    // ------------------------------------------------------------------ social

    @Test
    void likeUnaVoltaSola() {
        Long id = recensioneDiAnna();
        socialService.aggiungiLike("bruno", id);
        socialService.aggiungiLike("bruno", id);
        RecensioneDto r = recensioniService.trovaPerId(id, "bruno");
        assertEquals(1, r.numeroLike());
        assertTrue(r.likeDaUtenteCorrente());
        socialService.rimuoviLike("bruno", id);
        assertEquals(0, recensioniService.trovaPerId(id, "bruno").numeroLike());
    }

    @Test
    void commentiEStatistiche() {
        Long id = recensioneDiAnna();
        CommentoForm c = new CommentoForm();
        c.setTesto("D'accordissimo!");
        Long idCommento = socialService.scriviCommento("bruno", id, c);
        assertEquals(1, recensioniService.consultaCommenti(id).size());
        assertEquals(1, recensioniService.contaCommentiRicevuti("anna"));
        assertThrows(OperazioneNonConsentitaException.class, () -> socialService.eliminaCommento("anna", idCommento));
        assertEquals(id, socialService.eliminaCommento("bruno", idCommento));
        assertTrue(recensioniService.consultaCommenti(id).isEmpty());
    }

    @Test
    void followEFeedSeguiti() {
        recensioneDiAnna();
        assertTrue(socialService.consultaSeguiti("bruno", 0).isEmpty());   // appena registrato: nessuno seguito
        assertThrows(OperazioneNonConsentitaException.class, () -> socialService.follow("bruno", "bruno"));
        socialService.follow("bruno", "anna");
        assertEquals(1, socialService.consultaSeguiti("bruno", 0).size());
        var profilo = socialService.consultaProfilo("anna", "bruno");
        assertEquals(1, profilo.numeroFollower());
        assertTrue(profilo.seguitoDaUtenteCorrente());
        socialService.unfollow("bruno", "anna");
        assertEquals(0, socialService.consultaProfilo("anna", null).numeroFollower());
    }

    @Test
    void profiloNuovoEVuoto() {
        var p = socialService.consultaProfilo("bruno", "bruno");
        assertTrue(p.profiloProprio());
        assertEquals(0, p.numeroFollower());
        assertEquals(0, p.numeroSeguiti());
        assertTrue(p.recensioni().isEmpty());
    }

    // ------------------------------------------------------------------ verificati

    @Test
    void preferitiEPlaylistSoloPerVerificati() {
        PlaylistForm f = new PlaylistForm();
        f.setTitolo("Viaggio");
        assertThrows(OperazioneNonConsentitaException.class, () -> verificatoService.creaPlaylist("anna", f));
        assertThrows(OperazioneNonConsentitaException.class,
                () -> verificatoService.aggiungiPreferito("anna", TipoContenuto.ALBUM, "6237061"));

        rendiVerificato("anna");
        verificatoService.aggiungiPreferito("anna", TipoContenuto.ALBUM, "6237061");
        verificatoService.aggiungiPreferito("anna", TipoContenuto.ALBUM, "6237061");   // seconda volta: ignorata
        assertEquals(1, verificatoService.consultaPreferiti("anna").size());
        assertTrue(verificatoService.isPreferito("anna", TipoContenuto.ALBUM, "6237061"));

        Long idPlaylist = verificatoService.creaPlaylist("anna", f);
        verificatoService.aggiungiBrano("anna", idPlaylist, "63480987");
        verificatoService.aggiungiBrano("anna", idPlaylist, "63480986");
        assertThrows(OperazioneNonConsentitaException.class, () -> verificatoService.aggiungiBrano("anna", idPlaylist, "63480987"));
        var p = verificatoService.trovaPlaylist(idPlaylist);
        assertEquals(List.of("63480987", "63480986"), p.brani().stream().map(b -> b.idApi()).toList());   // ordine mantenuto
        verificatoService.rimuoviBrano("anna", idPlaylist, "63480987");
        assertEquals(1, verificatoService.consultaPlaylist("anna").get(0).numeroBrani());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void richiestaDiVerificaApprovata() {
        RichiestaVerificaForm f = new RichiestaVerificaForm();
        f.setMotivazione("Scrivo di musica da anni.");
        verificatoService.inviaRichiestaVerifica("anna", f);
        assertThrows(OperazioneNonConsentitaException.class, () -> verificatoService.inviaRichiestaVerifica("anna", f));

        var richieste = moderazioneService.consultaRichiesteVerifica();
        assertEquals(1, richieste.size());
        moderazioneService.approvaVerifica(richieste.get(0).id());
        assertTrue(verificatoService.haBadge("anna"));
        assertFalse(verificatoService.haRichiestaInAttesa("anna"));
    }

    // ------------------------------------------------------------------ moderazione

    @Test
    @WithMockUser(roles = "ADMIN")
    void segnalazioneERimozione() {
        Long id = recensioneDiAnna();
        SegnalazioneForm s = new SegnalazioneForm();
        s.setMotivo("Spam");
        assertThrows(OperazioneNonConsentitaException.class, () -> socialService.segnalaRecensione("anna", id, s));
        socialService.segnalaRecensione("bruno", id, s);
        var segnalazioni = moderazioneService.consultaSegnalazioni();
        assertEquals(1, segnalazioni.size());
        assertEquals("anna", segnalazioni.get(0).autoreContenuto());

        moderazioneService.rimuoviSegnalazione(segnalazioni.get(0).id());
        assertTrue(moderazioneService.consultaSegnalazioni().isEmpty());
        moderazioneService.rimuoviRecensione(id);
        assertTrue(recensioniService.recensioniDiUtente("anna", null).isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unAmministratoreNonRecensisceENonEVerificato() {
        registra("moderatore");
        var admin = accountService.trovaEntita("moderatore");
        admin.setAmministratore(true);

        assertThrows(OperazioneNonConsentitaException.class,
                () -> recensioniService.scriviRecensione("moderatore", TipoContenuto.ALBUM, "6237061", recensione(4)));
        assertThrows(OperazioneNonConsentitaException.class, () -> accountService.impostaVerificato(admin.getId(), true));
        Long id = recensioneDiAnna();
        CommentoForm c = new CommentoForm();
        c.setTesto("Commento da admin");
        assertThrows(OperazioneNonConsentitaException.class, () -> socialService.scriviCommento("moderatore", id, c));
        RichiestaVerificaForm f = new RichiestaVerificaForm();
        f.setMotivazione("Vorrei il badge");
        assertThrows(OperazioneNonConsentitaException.class, () -> verificatoService.inviaRichiestaVerifica("moderatore", f));
    }

    @Test
    @WithMockUser(roles = "REGISTRATO")
    void laModerazioneRichiedeAdmin() {
        assertThrows(AuthorizationDeniedException.class, () -> moderazioneService.consultaSegnalazioni());
    }
}
