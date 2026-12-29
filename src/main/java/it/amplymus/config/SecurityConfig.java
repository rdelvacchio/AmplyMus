package it.amplymus.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Chi puo' vedere cosa. Due "catene" di filtri:
 * 1) /admin/**  -> area riservata: solo ROLE_ADMIN, con la SUA pagina di login /admin/login.
 * 2) tutto il resto -> sito pubblico, login su /login.
 * Il login usa UtenteDetailsService e confronta la password con BCrypt.
 * {@code @EnableMethodSecurity} attiva {@code @PreAuthorize} sui service (es. ModerazioneServiceImpl).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain areaRiservata(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/admin/**", "/admin")
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/admin/login").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .formLogin(form -> form
                .loginPage("/admin/login")          // GET: la pagina; POST: lo gestisce Spring
                .defaultSuccessUrl("/admin", true)
                .failureUrl("/admin/login?error"))
            .logout(logout -> logout
                .logoutUrl("/admin/logout")
                .logoutSuccessUrl("/admin/login?logout"));
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain sito(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**", "/img/**", "/error/**", "/error").permitAll()
                .requestMatchers("/", "/ricerca", "/login", "/registrazione").permitAll()
                // pagine che si possono solo GUARDARE senza login (i POST sugli stessi indirizzi richiedono il login)
                .requestMatchers(HttpMethod.GET, "/artista/*", "/album/*", "/brano/*",
                                 "/profilo/*", "/recensione/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/playlist/nuova").hasRole("VERIFICATO")
                .requestMatchers(HttpMethod.GET, "/playlist/*").permitAll()
                // funzioni da utente verificato
                .requestMatchers("/playlist/**", "/preferiti/**").hasRole("VERIFICATO")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")                // la nostra pagina, non quella grigia di Spring
                .defaultSuccessUrl("/")
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll());
        return http.build();
    }

    /** Usato dal login e, piu' avanti, da AccountServiceImpl per salvare l'hash della password. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
