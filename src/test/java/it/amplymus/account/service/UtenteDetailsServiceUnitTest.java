package it.amplymus.account.service;

import it.amplymus.account.dao.UtenteDAO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static it.amplymus.testutil.Entita.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Unit test del login: i ruoli di Spring Security derivano dai flag dell'utente. */
@ExtendWith(MockitoExtension.class)
class UtenteDetailsServiceUnitTest {

    @Mock UtenteDAO utenteDAO;
    @InjectMocks UtenteDetailsService detailsService;

    private Set<String> ruoli(UserDetails u) {
        return u.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Utente registrato: solo ROLE_REGISTRATO, password = hash salvato")
    void registrato() {
        when(utenteDAO.findByUsername("luca.moretti")).thenReturn(Optional.of(utente(1, "luca.moretti")));

        UserDetails u = detailsService.loadUserByUsername("luca.moretti");

        assertEquals(Set.of("ROLE_REGISTRATO"), ruoli(u));
        assertEquals("HASH", u.getPassword());
    }

    @Test
    @DisplayName("Utente verificato: anche ROLE_VERIFICATO")
    void verificatoHaRuolo() {
        when(utenteDAO.findByUsername("giulia.rossi")).thenReturn(Optional.of(verificato(2, "giulia.rossi")));

        assertEquals(Set.of("ROLE_REGISTRATO", "ROLE_VERIFICATO"), ruoli(detailsService.loadUserByUsername("giulia.rossi")));
    }

    @Test
    @DisplayName("Amministratore: ROLE_ADMIN e mai ROLE_VERIFICATO")
    void amministratoreHaRuolo() {
        var admin = amministratore(9, "admin");
        admin.setVerificato(true);   // anche se il flag fosse acceso per errore
        when(utenteDAO.findByUsername("admin")).thenReturn(Optional.of(admin));

        assertEquals(Set.of("ROLE_REGISTRATO", "ROLE_ADMIN"), ruoli(detailsService.loadUserByUsername("admin")));
    }

    @Test
    @DisplayName("Username inesistente: credenziali non valide")
    void inesistente() {
        when(utenteDAO.findByUsername("nessuno")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> detailsService.loadUserByUsername("nessuno"));
    }
}
