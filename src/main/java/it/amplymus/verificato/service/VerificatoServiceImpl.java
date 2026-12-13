package it.amplymus.verificato.service;

import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.catalogo.model.ContenutoAPI;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.verificato.dao.PlaylistDAO;
import it.amplymus.verificato.dao.PreferitoDAO;
import it.amplymus.verificato.dao.RichiestaVerificaDAO;
import it.amplymus.verificato.dto.PlaylistDto;
import it.amplymus.verificato.dto.PlaylistForm;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.dto.RichiestaVerificaForm;
import it.amplymus.verificato.dto.StatisticheDto;
import it.amplymus.verificato.model.Playlist;
import it.amplymus.verificato.model.Preferito;
import it.amplymus.verificato.model.RichiestaVerifica;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Usa solo i DAO del proprio sottosistema (PlaylistDAO, PreferitoDAO, RichiestaVerificaDAO).
 * Utenti, contenuti musicali e numeri delle recensioni li chiede agli altri service.
 */
@Service
@Transactional
public class VerificatoServiceImpl implements VerificatoService {

    private final PlaylistDAO playlistDAO;
    private final PreferitoDAO preferitoDAO;
    private final RichiestaVerificaDAO richiestaDAO;
    private final AccountService accountService;
    private final CatalogoService catalogoService;
    private final RecensioniService recensioniService;

    public VerificatoServiceImpl(PlaylistDAO playlistDAO, PreferitoDAO preferitoDAO, RichiestaVerificaDAO richiestaDAO,
                                 AccountService accountService, CatalogoService catalogoService,
                                 RecensioniService recensioniService) {
        this.playlistDAO = playlistDAO;
        this.preferitoDAO = preferitoDAO;
        this.richiestaDAO = richiestaDAO;
        this.accountService = accountService;
        this.catalogoService = catalogoService;
        this.recensioniService = recensioniService;
    }

    // ------------------------------------------------------------------ richiesta di verifica e badge

    @Override
    public void inviaRichiestaVerifica(String username, RichiestaVerificaForm form) {
        Utente u = accountService.trovaEntita(username);
        if (u.isAmministratore()) {
            throw new OperazioneNonConsentitaException("Gli amministratori non possono richiedere la verifica.");
        }
        if (u.isVerificato()) {
            throw new OperazioneNonConsentitaException("Il tuo account e' gia' verificato.");
        }
        if (richiestaDAO.existsByUtenteUsername(u.getUsername())) {
            throw new OperazioneNonConsentitaException("Hai gia' una richiesta in attesa.");
        }
        RichiestaVerifica r = new RichiestaVerifica();
        r.setUtente(u);
        r.setMotivazione(form.getMotivazione().strip());
        r.setData(LocalDateTime.now());
        richiestaDAO.save(r);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean haRichiestaInAttesa(String username) {
        return richiestaDAO.existsByUtenteUsername(username);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean haBadge(String username) {
        return accountService.trovaPerUsername(username).verificato();   // il vincolo nel DB esclude gli admin
    }

    @Override
    @Transactional(readOnly = true)
    public StatisticheDto consultaStatistiche(String username) {
        return new StatisticheDto(recensioniService.contaRecensioni(username),
                recensioniService.contaLikeRicevuti(username),
                recensioniService.contaCommentiRicevuti(username));
    }

    // ------------------------------------------------------------------ playlist

    @Override
    public Long creaPlaylist(String username, PlaylistForm form) {
        Playlist p = new Playlist();
        p.setAutore(verificato(username));
        p.setTitolo(form.getTitolo().strip());
        return playlistDAO.save(p).getId();
    }

    @Override
    public void rinominaPlaylist(String username, Long idPlaylist, PlaylistForm form) {
        playlistDi(username, idPlaylist).setTitolo(form.getTitolo().strip());
    }

    @Override
    public void aggiungiBrano(String username, Long idPlaylist, String idApiBrano) {
        Playlist p = playlistDi(username, idPlaylist);
        Brano brano = (Brano) catalogoService.ottieniOCrea(TipoContenuto.BRANO, idApiBrano);
        if (p.getBrani().stream().anyMatch(b -> b.getIdApi().equals(brano.getIdApi()))) {
            throw new OperazioneNonConsentitaException("Il brano e' gia' in \"" + p.getTitolo() + "\".");
        }
        p.getBrani().add(brano);
    }

    @Override
    public void rimuoviBrano(String username, Long idPlaylist, String idApiBrano) {
        Playlist p = playlistDi(username, idPlaylist);
        p.getBrani().removeIf(b -> String.valueOf(b.getIdApi()).equals(idApiBrano));
        catalogoService.eliminaContenutiInutilizzati();
    }

    @Override
    public void eliminaPlaylist(String username, Long idPlaylist) {
        playlistDAO.delete(playlistDi(username, idPlaylist));
        catalogoService.eliminaContenutiInutilizzati();
    }

    @Override
    @Transactional(readOnly = true)
    public PlaylistDto trovaPlaylist(Long idPlaylist) {
        Playlist p = playlistDAO.findById(idPlaylist)
                .orElseThrow(() -> new RisorsaNonTrovataException("Playlist non trovata"));
        List<ContenutoDto> brani = p.getBrani().stream().map(catalogoService::descriviContenuto).toList();
        return new PlaylistDto(p.getId(), p.getTitolo(), p.getAutore().getUsername(), brani.size(), brani);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlaylistDto> consultaPlaylist(String usernameProprietario) {
        return playlistDAO.findByAutoreUsernameOrderByTitolo(usernameProprietario).stream()
                .map(p -> new PlaylistDto(p.getId(), p.getTitolo(), p.getAutore().getUsername(),
                        p.getBrani().size(), List.of()))
                .toList();
    }

    // ------------------------------------------------------------------ preferiti

    @Override
    public void aggiungiPreferito(String username, TipoContenuto tipo, String idApi) {
        Utente u = verificato(username);
        if (isPreferito(username, tipo, idApi)) return;            // gia' tra i preferiti: niente da fare
        ContenutoAPI contenuto = catalogoService.ottieniOCrea(tipo, idApi);
        preferitoDAO.save(new Preferito(u, contenuto));
    }

    @Override
    public void rimuoviPreferito(String username, TipoContenuto tipo, String idApi) {
        cercaPreferito(username, tipo, idApi).ifPresent(preferitoDAO::delete);
        catalogoService.eliminaContenutiInutilizzati();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isPreferito(String username, TipoContenuto tipo, String idApi) {
        return username != null && cercaPreferito(username, tipo, idApi).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContenutoDto> consultaPreferiti(String usernameProprietario) {
        return preferitoDAO.findByUtenteUsername(usernameProprietario).stream()
                .map(p -> catalogoService.descriviContenuto(p.getContenuto()))
                .toList();
    }

    // ------------------------------------------------------------------ moderazione

    @Override
    @Transactional(readOnly = true)
    public List<RichiestaVerificaDto> elencoRichiesteInAttesa() {
        return richiestaDAO.findAllByOrderByDataAsc().stream()
                .map(r -> new RichiestaVerificaDto(r.getId(), r.getUtente().getUsername(), r.getMotivazione(), r.getData()))
                .toList();
    }

    @Override
    public void approvaRichiesta(Long idRichiesta) {
        RichiestaVerifica r = trovaRichiesta(idRichiesta);
        if (r.getUtente().isAmministratore()) {
            throw new OperazioneNonConsentitaException("Un amministratore non puo' essere verificato: rifiuta la richiesta.");
        }
        accountService.impostaVerificato(r.getUtente().getId(), true);
        richiestaDAO.delete(r);
    }

    @Override
    public void rifiutaRichiesta(Long idRichiesta) {
        richiestaDAO.delete(trovaRichiesta(idRichiesta));
    }

    // ------------------------------------------------------------------ supporto

    /** L'utente, solo se e' verificato. */
    private Utente verificato(String username) {
        Utente u = accountService.trovaEntita(username);
        if (!u.isVerificato() || u.isAmministratore()) {
            throw new OperazioneNonConsentitaException("Funzione riservata agli utenti verificati.");
        }
        return u;
    }

    /** La playlist, solo se appartiene all'utente. */
    private Playlist playlistDi(String username, Long idPlaylist) {
        Utente u = verificato(username);
        Playlist p = playlistDAO.findById(idPlaylist)
                .orElseThrow(() -> new RisorsaNonTrovataException("Playlist non trovata"));
        if (!p.getAutore().getId().equals(u.getId())) {
            throw new OperazioneNonConsentitaException("Puoi modificare solo le tue playlist.");
        }
        return p;
    }

    private Optional<Preferito> cercaPreferito(String username, TipoContenuto tipo, String idApi) {
        long id;
        try {
            id = Long.parseLong(idApi);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
        return switch (tipo) {
            case ARTISTA -> preferitoDAO.findByUtenteUsernameAndArtistaIdApi(username, id);
            case ALBUM -> preferitoDAO.findByUtenteUsernameAndAlbumIdApi(username, id);
            case BRANO -> preferitoDAO.findByUtenteUsernameAndBranoIdApi(username, id);
        };
    }

    private RichiestaVerifica trovaRichiesta(Long idRichiesta) {
        return richiestaDAO.findById(idRichiesta)
                .orElseThrow(() -> new RisorsaNonTrovataException("Richiesta non trovata"));
    }
}
