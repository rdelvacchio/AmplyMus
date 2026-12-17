package it.amplymus.social.service;

import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.social.dto.CommentoForm;
import it.amplymus.social.dto.ProfiloDto;
import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.social.dto.SegnalazioneForm;

import java.util.List;
import java.util.Set;

/** Interazioni tra utenti: profili, home, like, commenti, follow e segnalazioni. */
public interface SocialService {

    /** Profilo pubblico di un utente (usernameCorrente null se visitatore). */
    ProfiloDto consultaProfilo(String usernameProfilo, String usernameCorrente);

    /** Sezione "Scopri": recensioni casuali, visibile anche ai visitatori. */
    List<RecensioneDto> consultaScopri(int quante, String usernameCorrente);

    /** Sezione "Seguiti": ultime recensioni degli utenti seguiti. Lista vuota = invito a seguire qualcuno. */
    List<RecensioneDto> consultaSeguiti(String username, int pagina);

    /** Username delle persone seguite (per il pulsante Segui nella sezione "Scopri"). Vuoto se visitatore. */
    Set<String> usernameSeguiti(String username);

    /** Like (una sola volta per recensione; un secondo like non cambia niente). */
    void aggiungiLike(String username, Long idRecensione);

    void rimuoviLike(String username, Long idRecensione);

    /** @return id del commento */
    Long scriviCommento(String username, Long idRecensione, CommentoForm form);

    /** Modifica di un proprio commento. */
    void modificaCommento(String username, Long idCommento, CommentoForm form);

    /** Eliminazione di un proprio commento. @return id della recensione a cui apparteneva */
    Long eliminaCommento(String username, Long idCommento);

    /** Per la moderazione: elimina senza controllare l'autore. */
    void rimuoviCommento(Long idCommento);

    /** @throws it.amplymus.common.exception.OperazioneNonConsentitaException se si prova a seguire se stessi */
    void follow(String username, String usernameDaSeguire);

    void unfollow(String username, String usernameDaNonSeguire);

    void segnalaRecensione(String username, Long idRecensione, SegnalazioneForm form);

    /** @return id della recensione a cui appartiene il commento */
    Long segnalaCommento(String username, Long idCommento, SegnalazioneForm form);

    // --- per la moderazione ---

    List<SegnalazioneDto> elencoSegnalazioni();

    void rimuoviSegnalazione(Long idSegnalazione);
}
