package it.amplymus.moderazione.service;

import it.amplymus.account.service.AccountService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.social.service.SocialService;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.service.VerificatoService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Facade: nessun DAO, solo deleghe agli altri service. Ogni metodo richiede il ruolo ADMIN. */
@Service
@Transactional
@PreAuthorize("hasRole('ADMIN')")
public class ModerazioneServiceImpl implements ModerazioneService {

    private final AccountService accountService;
    private final RecensioniService recensioniService;
    private final SocialService socialService;
    private final VerificatoService verificatoService;

    public ModerazioneServiceImpl(AccountService accountService, RecensioniService recensioniService,
                                  SocialService socialService, VerificatoService verificatoService) {
        this.accountService = accountService;
        this.recensioniService = recensioniService;
        this.socialService = socialService;
        this.verificatoService = verificatoService;
    }

    @Override
    public void rimuoviUtente(String username) {
        if (accountService.trovaEntita(username).isAmministratore()) {
            throw new OperazioneNonConsentitaException("Un amministratore non puo' essere rimosso da qui.");
        }
        accountService.eliminaAccount(username);
    }

    @Override
    public void rimuoviRecensione(Long idRecensione) {
        recensioniService.rimuoviRecensione(idRecensione);
    }

    @Override
    public void rimuoviCommento(Long idCommento) {
        socialService.rimuoviCommento(idCommento);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SegnalazioneDto> consultaSegnalazioni() {
        return socialService.elencoSegnalazioni();
    }

    @Override
    public void rimuoviSegnalazione(Long idSegnalazione) {
        socialService.rimuoviSegnalazione(idSegnalazione);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RichiestaVerificaDto> consultaRichiesteVerifica() {
        return verificatoService.elencoRichiesteInAttesa();
    }

    @Override
    public void approvaVerifica(Long idRichiesta) {
        verificatoService.approvaRichiesta(idRichiesta);
    }

    @Override
    public void rifiutaVerifica(Long idRichiesta) {
        verificatoService.rifiutaRichiesta(idRichiesta);
    }
}
