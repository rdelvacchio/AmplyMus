package it.amplymus.social.service;

import it.amplymus.account.model.Utente;
import it.amplymus.account.service.AccountService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.social.dao.SegnalazioneDAO;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.ProfiloDto;
import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.social.dto.SegnalazioneForm;
import it.amplymus.social.model.Segnalazione;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Usa solo il DAO del proprio sottosistema (SegnalazioneDAO).
 * Utenti, recensioni e commenti li ottiene da AccountService e RecensioniService:
 * le entity restituite restano gestite nella stessa transazione, quindi like e follow
 * si salvano modificando le loro collezioni.
 */
@Service
@Transactional
public class SocialServiceImpl implements SocialService {

    /** Recensioni per pagina nella sezione Seguiti. */
    private static final int PER_PAGINA = 10;

    private final SegnalazioneDAO segnalazioneDAO;
    private final AccountService accountService;
    private final RecensioniService recensioniService;

    public SocialServiceImpl(SegnalazioneDAO segnalazioneDAO, AccountService accountService,
                             RecensioniService recensioniService) {
        this.segnalazioneDAO = segnalazioneDAO;
        this.accountService = accountService;
        this.recensioniService = recensioniService;
    }

    // ------------------------------------------------------------------ profilo e home

    @Override
    @Transactional(readOnly = true)
    public ProfiloDto consultaProfilo(String usernameProfilo, String usernameCorrente) {
        var utente = accountService.trovaPerUsername(usernameProfilo);    // 404 se non esiste
        String u = utente.username();
        boolean proprio = u.equals(usernameCorrente);
        return new ProfiloDto(utente,
                recensioniService.recensioniDiUtente(u, usernameCorrente),
                accountService.contaFollower(u),
                accountService.contaSeguiti(u),
                !proprio && accountService.segue(usernameCorrente, u),
                proprio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecensioneDto> consultaScopri(int quante, String usernameCorrente) {
        return recensioniService.recensioniCasuali(quante, usernameCorrente);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecensioneDto> consultaSeguiti(String username, int pagina) {
        Utente utente = accountService.trovaEntita(username);
        return recensioniService.recensioniDiAutori(utente.getSeguiti(), pagina, PER_PAGINA, username);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> usernameSeguiti(String username) {
        if (username == null) return Set.of();
        return accountService.trovaEntita(username).getSeguiti().stream()
                .map(Utente::getUsername)
                .collect(Collectors.toSet());
    }

    // ------------------------------------------------------------------ like

    @Override
    public void aggiungiLike(String username, Long idRecensione) {
        Recensione r = recensioniService.trovaEntita(idRecensione);
        r.getLike().add(accountService.trovaEntita(username));       // Set: un secondo like non duplica
    }

    @Override
    public void rimuoviLike(String username, Long idRecensione) {
        Recensione r = recensioniService.trovaEntita(idRecensione);
        r.getLike().remove(accountService.trovaEntita(username));
    }

    // ------------------------------------------------------------------ commenti

    @Override
    public Long scriviCommento(String username, Long idRecensione, CommentoForm form) {
        Utente autore = accountService.trovaEntita(username);
        if (autore.isAmministratore()) {
            throw new OperazioneNonConsentitaException("Gli amministratori non possono commentare.");
        }
        Commento c = new Commento();
        c.setRecensione(recensioniService.trovaEntita(idRecensione));
        c.setAutore(autore);
        c.setTesto(form.getTesto().strip());
        c.setData(LocalDateTime.now());
        return recensioniService.salvaCommento(c);
    }

    @Override
    public void modificaCommento(String username, Long idCommento, CommentoForm form) {
        Commento c = recensioniService.trovaCommento(idCommento);
        controllaAutore(c, username);
        c.setTesto(form.getTesto().strip());
    }

    @Override
    public Long eliminaCommento(String username, Long idCommento) {
        Commento c = recensioniService.trovaCommento(idCommento);
        controllaAutore(c, username);
        Long idRecensione = c.getRecensione().getId();
        recensioniService.eliminaCommento(c);
        return idRecensione;
    }

    @Override
    public void rimuoviCommento(Long idCommento) {
        recensioniService.eliminaCommento(recensioniService.trovaCommento(idCommento));
    }

    // ------------------------------------------------------------------ follow

    @Override
    public void follow(String username, String usernameDaSeguire) {
        Utente io = accountService.trovaEntita(username);
        Utente altro = accountService.trovaEntita(usernameDaSeguire);
        if (io.getId().equals(altro.getId())) {
            throw new OperazioneNonConsentitaException("Non puoi seguire te stesso.");
        }
        io.getSeguiti().add(altro);
    }

    @Override
    public void unfollow(String username, String usernameDaNonSeguire) {
        Utente io = accountService.trovaEntita(username);
        io.getSeguiti().remove(accountService.trovaEntita(usernameDaNonSeguire));
    }

    // ------------------------------------------------------------------ segnalazioni

    @Override
    public void segnalaRecensione(String username, Long idRecensione, SegnalazioneForm form) {
        Recensione r = recensioniService.trovaEntita(idRecensione);
        if (r.getAutore().getUsername().equals(username)) {
            throw new OperazioneNonConsentitaException("Non puoi segnalare una tua recensione.");
        }
        Segnalazione s = nuovaSegnalazione(username, form);
        s.setRecensione(r);
        segnalazioneDAO.save(s);
    }

    @Override
    public Long segnalaCommento(String username, Long idCommento, SegnalazioneForm form) {
        Commento c = recensioniService.trovaCommento(idCommento);
        if (c.getAutore().getUsername().equals(username)) {
            throw new OperazioneNonConsentitaException("Non puoi segnalare un tuo commento.");
        }
        Segnalazione s = nuovaSegnalazione(username, form);
        s.setCommento(c);
        segnalazioneDAO.save(s);
        return c.getRecensione().getId();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SegnalazioneDto> elencoSegnalazioni() {
        return segnalazioneDAO.findAllByOrderByDataDesc().stream().map(s -> {
            boolean recensione = s.getRecensione() != null;
            Long id = recensione ? s.getRecensione().getId() : s.getCommento().getId();
            String testo = recensione
                    ? s.getRecensione().getTitolo() + " - " + s.getRecensione().getTesto()
                    : s.getCommento().getTesto();
            String autore = recensione
                    ? s.getRecensione().getAutore().getUsername()
                    : s.getCommento().getAutore().getUsername();
            Long idRecensione = recensione ? id : s.getCommento().getRecensione().getId();
            return new SegnalazioneDto(s.getId(), s.getMotivo(), s.getData(), s.getAutore().getUsername(),
                    recensione ? "RECENSIONE" : "COMMENTO", id, idRecensione, testo, autore);
        }).toList();
    }

    @Override
    public void rimuoviSegnalazione(Long idSegnalazione) {
        Segnalazione s = segnalazioneDAO.findById(idSegnalazione)
                .orElseThrow(() -> new RisorsaNonTrovataException("Segnalazione non trovata"));
        segnalazioneDAO.delete(s);
    }

    // ------------------------------------------------------------------ supporto

    private Segnalazione nuovaSegnalazione(String username, SegnalazioneForm form) {
        Segnalazione s = new Segnalazione();
        s.setAutore(accountService.trovaEntita(username));
        s.setMotivo(form.getMotivo().strip());
        s.setData(LocalDateTime.now());
        return s;
    }

    private static void controllaAutore(Commento c, String username) {
        if (!c.getAutore().getUsername().equals(username)) {
            throw new OperazioneNonConsentitaException("Puoi modificare o eliminare solo i tuoi commenti.");
        }
    }
}
