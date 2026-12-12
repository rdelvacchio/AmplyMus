package it.amplymus.recensioni.service;

import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.model.ContenutoAPI;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.dao.CommentoDAO;
import it.amplymus.recensioni.dao.RecensioneDAO;
import it.amplymus.recensioni.dto.CommentoDto;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.dto.RecensioneForm;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * Usa solo i DAO del proprio sottosistema (RecensioneDAO, CommentoDAO);
 * utenti e contenuti musicali li chiede ad AccountService e CatalogoService.
 */
@Service
@Transactional
public class RecensioniServiceImpl implements RecensioniService {

    private final RecensioneDAO recensioneDAO;
    private final CommentoDAO commentoDAO;
    private final AccountService accountService;
    private final CatalogoService catalogoService;

    public RecensioniServiceImpl(RecensioneDAO recensioneDAO, CommentoDAO commentoDAO,
                                 AccountService accountService, CatalogoService catalogoService) {
        this.recensioneDAO = recensioneDAO;
        this.commentoDAO = commentoDAO;
        this.accountService = accountService;
        this.catalogoService = catalogoService;
    }

    // ------------------------------------------------------------------ consultazione

    @Override
    @Transactional(readOnly = true)
    public List<RecensioneDto> consultaRecensioni(TipoContenuto tipo, String idApi, String usernameCorrente) {
        Long id = idNumerico(idApi);
        List<Recensione> lista = switch (tipo) {
            case ARTISTA -> recensioneDAO.findByArtistaIdApiOrderByDataDesc(id);
            case ALBUM -> recensioneDAO.findByAlbumIdApiOrderByDataDesc(id);
            case BRANO -> recensioneDAO.findByBranoIdApiOrderByDataDesc(id);
        };
        return versoDto(lista, usernameCorrente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentoDto> consultaCommenti(Long idRecensione) {
        return commentoDAO.findByRecensioneIdOrderByDataAsc(idRecensione).stream()
                .map(c -> new CommentoDto(c.getId(), c.getTesto(), c.getData(),
                        c.getAutore().getUsername(), c.getAutore().isVerificato()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RecensioneDto trovaPerId(Long idRecensione, String usernameCorrente) {
        return versoDto(trovaEntita(idRecensione), usernameCorrente);
    }

    @Override
    @Transactional(readOnly = true)
    public Long idRecensioneDi(String username, TipoContenuto tipo, String idApi) {
        if (username == null) return null;
        Long id = idNumerico(idApi);
        List<Recensione> lista = switch (tipo) {
            case ARTISTA -> recensioneDAO.findByArtistaIdApiOrderByDataDesc(id);
            case ALBUM -> recensioneDAO.findByAlbumIdApiOrderByDataDesc(id);
            case BRANO -> recensioneDAO.findByBranoIdApiOrderByDataDesc(id);
        };
        return lista.stream().filter(r -> r.getAutore().getUsername().equals(username))
                .map(Recensione::getId).findFirst().orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecensioneDto> recensioniDiUtente(String username, String usernameCorrente) {
        return versoDto(recensioneDAO.findByAutoreUsernameOrderByDataDesc(username), usernameCorrente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecensioneDto> recensioniCasuali(int quante, String usernameCorrente) {
        return versoDto(recensioneDAO.findCasuali(quante), usernameCorrente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecensioneDto> recensioniDiAutori(Collection<Utente> autori, int pagina, int perPagina,
                                                  String usernameCorrente) {
        if (autori.isEmpty()) return List.of();
        return versoDto(recensioneDAO.findByAutoreInOrderByDataDesc(autori, PageRequest.of(pagina, perPagina)),
                usernameCorrente);
    }

    @Override
    @Transactional(readOnly = true)
    public long contaRecensioni(String username) {
        return recensioneDAO.countByAutoreUsername(username);
    }

    @Override
    @Transactional(readOnly = true)
    public long contaLikeRicevuti(String username) {
        return recensioneDAO.contaLikeRicevuti(username);
    }

    @Override
    @Transactional(readOnly = true)
    public long contaCommentiRicevuti(String username) {
        return recensioneDAO.contaCommentiRicevuti(username);
    }

    // ------------------------------------------------------------------ scrittura, modifica, eliminazione

    @Override
    public Long scriviRecensione(String username, TipoContenuto tipo, String idApi, RecensioneForm form) {
        if (idRecensioneDi(username, tipo, idApi) != null) {
            throw new OperazioneNonConsentitaException("Hai gia' recensito questo contenuto: puoi modificare la tua recensione.");
        }
        Utente autore = accountService.trovaEntita(username);
        controllaNonAmministratore(autore);
        ContenutoAPI contenuto = catalogoService.ottieniOCrea(tipo, idApi);   // lo salva se e' la prima volta
        Recensione r = new Recensione();
        r.setAutore(autore);
        r.setContenuto(contenuto);
        copiaForm(form, r);
        r.setData(LocalDateTime.now());
        return recensioneDAO.save(r).getId();
    }

    @Override
    public void modificaRecensione(String username, Long idRecensione, RecensioneForm form) {
        Recensione r = trovaEntita(idRecensione);
        controllaAutore(r.getAutore(), username);
        controllaNonAmministratore(r.getAutore());
        copiaForm(form, r);
    }

    @Override
    public void eliminaRecensione(String username, Long idRecensione) {
        Recensione r = trovaEntita(idRecensione);
        controllaAutore(r.getAutore(), username);
        recensioneDAO.delete(r);                          // like, commenti e segnalazioni: ON DELETE CASCADE
        catalogoService.eliminaContenutiInutilizzati();   // il contenuto, se non lo usa piu' nessuno
    }

    @Override
    public void rimuoviRecensione(Long idRecensione) {
        recensioneDAO.delete(trovaEntita(idRecensione));
        catalogoService.eliminaContenutiInutilizzati();
    }

    // ------------------------------------------------------------------ supporto per Social

    @Override
    public Recensione trovaEntita(Long idRecensione) {
        return recensioneDAO.findById(idRecensione)
                .orElseThrow(() -> new RisorsaNonTrovataException("Recensione non trovata"));
    }

    @Override
    public Commento trovaCommento(Long idCommento) {
        return commentoDAO.findById(idCommento)
                .orElseThrow(() -> new RisorsaNonTrovataException("Commento non trovato"));
    }

    @Override
    public Long salvaCommento(Commento commento) {
        return commentoDAO.save(commento).getId();
    }

    @Override
    public void eliminaCommento(Commento commento) {
        commento.getRecensione().getCommenti().remove(commento);   // tiene allineata la lista in memoria
        commentoDAO.delete(commento);
    }

    // ------------------------------------------------------------------ conversioni

    private List<RecensioneDto> versoDto(List<Recensione> lista, String usernameCorrente) {
        return lista.stream().map(r -> versoDto(r, usernameCorrente)).toList();
    }

    private RecensioneDto versoDto(Recensione r, String usernameCorrente) {
        boolean like = usernameCorrente != null && recensioneDAO.haMessoLike(r.getId(), usernameCorrente);
        return new RecensioneDto(r.getId(), r.getTitolo(), r.getTesto(), r.getValutazione(), r.getData(),
                r.getAutore().getUsername(), r.getAutore().isVerificato(),
                catalogoService.descriviContenuto(r.getContenuto()),
                recensioneDAO.contaLike(r.getId()), commentoDAO.countByRecensioneId(r.getId()), like);
    }

    private static void copiaForm(RecensioneForm form, Recensione r) {
        r.setTitolo(form.getTitolo().strip());
        r.setTesto(form.getTesto().strip());
        r.setValutazione(form.getValutazione());
    }

    private static void controllaAutore(Utente autore, String username) {
        if (!autore.getUsername().equals(username)) {
            throw new OperazioneNonConsentitaException("Puoi modificare o eliminare solo le tue recensioni.");
        }
    }

    /** Gli amministratori moderano: non scrivono ne' modificano recensioni. */
    private static void controllaNonAmministratore(Utente u) {
        if (u.isAmministratore()) {
            throw new OperazioneNonConsentitaException("Gli amministratori non possono scrivere recensioni.");
        }
    }

    private static Long idNumerico(String idApi) {
        try {
            return Long.parseLong(idApi);
        } catch (NumberFormatException e) {
            throw new RisorsaNonTrovataException("Contenuto non trovato");
        }
    }
}
