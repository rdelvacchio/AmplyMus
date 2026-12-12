package it.amplymus.account.service;

import it.amplymus.account.dao.UtenteDAO;
import it.amplymus.account.dto.ModificaProfiloForm;
import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.model.Utente;
import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.exception.OperazioneNonConsentitaException;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Implementazione del sottosistema Account.
 * Username ed email si salvano sempre in minuscolo (il database lo impone con un CHECK).
 * La password si salva solo come hash BCrypt (bean PasswordEncoder in SecurityConfig).
 */
@Service
@Transactional
public class AccountServiceImpl implements AccountService {

    private final UtenteDAO utenteDAO;
    private final PasswordEncoder passwordEncoder;
    private final CatalogoService catalogoService;

    public AccountServiceImpl(UtenteDAO utenteDAO, PasswordEncoder passwordEncoder, CatalogoService catalogoService) {
        this.utenteDAO = utenteDAO;
        this.passwordEncoder = passwordEncoder;
        this.catalogoService = catalogoService;
    }

    @Override
    public UtenteDto registra(RegistrazioneForm form) {
        String username = minuscolo(form.getUsername());
        String email = minuscolo(form.getEmail());
        if (!form.getPassword().equals(form.getConfermaPassword())) {
            throw new OperazioneNonConsentitaException("Le due password non coincidono");
        }
        if (utenteDAO.existsByUsername(username)) {
            throw new OperazioneNonConsentitaException("Username gia' in uso");
        }
        if (utenteDAO.existsByEmail(email)) {
            throw new OperazioneNonConsentitaException("Email gia' registrata");
        }
        Utente u = new Utente();
        u.setUsername(username);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(form.getPassword()));
        return versoDto(utenteDAO.save(u));
    }

    @Override
    public UtenteDto modificaProfilo(String username, ModificaProfiloForm form) {
        Utente u = trovaEntita(username);
        String email = minuscolo(form.getEmail());
        if (!email.equals(u.getEmail()) && utenteDAO.existsByEmail(email)) {
            throw new OperazioneNonConsentitaException("Email gia' usata da un altro utente");
        }
        u.setEmail(email);
        u.setBio(vuotoComeNull(form.getBio()));
        if (form.getNuovaPassword() != null && !form.getNuovaPassword().isBlank()) {
            if (form.getNuovaPassword().length() < 8) {
                throw new OperazioneNonConsentitaException("La nuova password deve avere almeno 8 caratteri");
            }
            u.setPassword(passwordEncoder.encode(form.getNuovaPassword()));
        }
        return versoDto(u);     // niente save(): l'entity e' gestita, Hibernate salva a fine transazione
    }

    @Override
    public void eliminaAccount(String username) {
        utenteDAO.eliminaPerId(trovaEntita(username).getId());   // tutto il resto: ON DELETE CASCADE
        catalogoService.eliminaContenutiInutilizzati();   // e i contenuti che usava solo lui
    }

    @Override
    @Transactional(readOnly = true)
    public List<UtenteDto> cercaPerUsername(String testo) {
        return utenteDAO.findByUsernameContainingIgnoreCaseOrderByUsername(testo.strip())
                .stream().map(AccountServiceImpl::versoDto).toList();
    }

    @Override
    public void impostaVerificato(Long idUtente, boolean verificato) {
        Utente u = utenteDAO.findById(idUtente)
                .orElseThrow(() -> new RisorsaNonTrovataException("Utente non trovato"));
        if (verificato && u.isAmministratore()) {
            throw new OperazioneNonConsentitaException("Un amministratore non puo' essere verificato.");
        }
        u.setVerificato(verificato);
    }

    @Override
    @Transactional(readOnly = true)
    public UtenteDto trovaPerUsername(String username) {
        return versoDto(trovaEntita(username));
    }

    @Override
    @Transactional(readOnly = true)
    public Utente trovaEntita(String username) {
        return utenteDAO.findByUsername(minuscolo(username))
                .orElseThrow(() -> new RisorsaNonTrovataException("Utente non trovato: " + username));
    }

    @Override
    @Transactional(readOnly = true)
    public long contaFollower(String username) {
        return utenteDAO.contaFollower(trovaEntita(username).getId());
    }

    @Override
    @Transactional(readOnly = true)
    public long contaSeguiti(String username) {
        return utenteDAO.contaSeguiti(trovaEntita(username).getId());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean segue(String follower, String seguito) {
        return follower != null && utenteDAO.segue(minuscolo(follower), minuscolo(seguito));
    }

    // --- supporto

    static UtenteDto versoDto(Utente u) {
        return new UtenteDto(u.getId(), u.getUsername(), u.getBio(), u.isVerificato());
    }

    private static String minuscolo(String s) {
        return s == null ? "" : s.strip().toLowerCase(Locale.ROOT);
    }

    private static String vuotoComeNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
