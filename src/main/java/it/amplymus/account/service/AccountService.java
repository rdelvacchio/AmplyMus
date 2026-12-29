package it.amplymus.account.service;

import it.amplymus.account.dto.ModificaProfiloForm;
import it.amplymus.account.dto.RegistrazioneForm;
import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.model.Utente;

import java.util.List;

/**
 * Gestione degli account.
 * Login e logout non compaiono qui: li esegue Spring Security, che carica l'utente con UtenteDetailsService.
 * Username ed email sono sempre confrontati e salvati in minuscolo, senza spazi iniziali e finali.
 */
public interface AccountService {

    /**
     * Registra un nuovo utente.
     *
     * @param form dati della pagina di registrazione, gia' validati (formato di username, email e password)
     * @return l'utente creato
     * @pre form != null e i suoi campi rispettano i vincoli di RegistrazioneForm
     * @pre form.password = form.confermaPassword
     * @pre non esiste un utente con lo stesso username ne' con la stessa email
     * @post esiste un nuovo utente con username ed email in minuscolo, password salvata solo come hash,
     *       bio vuota, non verificato e non amministratore
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se password e conferma sono diverse,
     *         se lo username o l'email sono gia' in uso (nessun utente viene creato)
     */
    UtenteDto registra(RegistrazioneForm form);

    /**
     * Modifica il profilo dell'utente: email, bio ed eventualmente password.
     *
     * @param username utente autenticato
     * @param form     nuovi dati; una nuova password vuota lascia invariata quella attuale
     * @return il profilo aggiornato
     * @pre esiste un utente con questo username
     * @pre la nuova email non appartiene a un altro utente
     * @pre la nuova password, se presente, ha almeno 8 caratteri
     * @post email = form.email in minuscolo; bio = form.bio senza spazi esterni (null se vuota)
     * @post se form.nuovaPassword non e' vuota, la password salvata e' l'hash della nuova; altrimenti non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se l'email e' gia' usata da un altro
     *         utente o la nuova password e' troppo corta (il profilo non cambia)
     */
    UtenteDto modificaProfilo(String username, ModificaProfiloForm form);

    /**
     * Elimina il proprio account con tutti i suoi contenuti.
     *
     * @param username utente autenticato
     * @pre esiste un utente con questo username
     * @post l'utente non esiste piu', e con lui recensioni, commenti, like, follow, segnalazioni, richiesta di
     *       verifica, playlist e preferiti (ON DELETE CASCADE)
     * @post nel catalogo non restano artisti, album o brani usati solo da lui
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    void eliminaAccount(String username);

    /**
     * Cerca gli utenti il cui username contiene il testo, senza distinguere maiuscole e minuscole.
     *
     * @param testo parte dello username
     * @return utenti trovati, ordinati per username (lista vuota se nessuno)
     * @pre testo != null
     * @post il database non cambia
     */
    List<UtenteDto> cercaPerUsername(String testo);

    /**
     * Assegna o toglie il badge di utente verificato.
     *
     * @param idUtente   id dell'utente
     * @param verificato true per assegnare il badge, false per toglierlo
     * @pre esiste un utente con questo id
     * @pre se verificato = true, l'utente non e' amministratore
     * @post utente.verificato = verificato
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     * @throws it.amplymus.common.exception.OperazioneNonConsentitaException se si verifica un amministratore
     */
    void impostaVerificato(Long idUtente, boolean verificato);

    /**
     * Dati pubblici di un utente.
     *
     * @pre esiste un utente con questo username
     * @post il database non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    UtenteDto trovaPerUsername(String username);

    /**
     * Restituisce l'entity: serve agli altri service per creare associazioni
     * (autore di una recensione, utenti seguiti...) dentro la stessa transazione.
     *
     * @pre esiste un utente con questo username (anche scritto con maiuscole o spazi esterni)
     * @post il database non cambia
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    Utente trovaEntita(String username);

    // --- follow (i dati stanno nella tabella follow, che appartiene all'utente) ---

    /**
     * Numero di utenti che seguono l'utente.
     *
     * @pre esiste un utente con questo username
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    long contaFollower(String username);

    /**
     * Numero di utenti seguiti dall'utente.
     *
     * @pre esiste un utente con questo username
     * @throws it.amplymus.common.exception.RisorsaNonTrovataException se l'utente non esiste
     */
    long contaSeguiti(String username);

    /**
     * Dice se follower segue seguito.
     *
     * @param follower utente corrente, null per un visitatore
     * @param seguito  utente del profilo
     * @return false se follower e' null (un visitatore non segue nessuno)
     * @post il database non cambia
     */
    boolean segue(String follower, String seguito);
}
