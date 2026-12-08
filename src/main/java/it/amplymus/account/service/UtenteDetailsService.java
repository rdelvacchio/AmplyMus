package it.amplymus.account.service;

import it.amplymus.account.dao.UtenteDAO;
import it.amplymus.account.model.Utente;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Ponte tra la tabella utente e Spring Security (realizza Login di AccountService).
 * I boolean dell'entity diventano authority: ROLE_REGISTRATO sempre, più ROLE_VERIFICATO e/o ROLE_ADMIN.
 * Login e logout li esegue Spring Security usando questa classe.
 */
@Service
public class UtenteDetailsService implements UserDetailsService {

    private final UtenteDAO utenteDAO;

    public UtenteDetailsService(UtenteDAO utenteDAO) {
        this.utenteDAO = utenteDAO;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Utente u = utenteDAO.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Credenziali non valide"));
        List<String> ruoli = new ArrayList<>(List.of("REGISTRATO"));
        if (u.isVerificato() && !u.isAmministratore()) ruoli.add("VERIFICATO");   // un admin non e' mai verificato
        if (u.isAmministratore()) ruoli.add("ADMIN");
        return User.withUsername(u.getUsername())
                .password(u.getPassword())
                .roles(ruoli.toArray(String[]::new))
                .build();
    }
}
