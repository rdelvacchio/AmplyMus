package it.amplymus.testutil;

import it.amplymus.account.model.Utente;
import it.amplymus.recensioni.model.Commento;
import it.amplymus.recensioni.model.Recensione;
import it.amplymus.verificato.model.Playlist;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Oggetti di prova per gli unit test.
 * Negli unit test non c'e' il database, quindi gli id (che di solito assegna il database)
 * vengono impostati a mano con ReflectionTestUtils.
 */
public final class Entita {

    private Entita() { }

    public static Utente utente(long id, String username) {
        Utente u = new Utente();
        ReflectionTestUtils.setField(u, "id", id);
        u.setUsername(username);
        u.setEmail(username + "@example.com");
        u.setPassword("HASH");
        return u;
    }

    public static Utente verificato(long id, String username) {
        Utente u = utente(id, username);
        u.setVerificato(true);
        return u;
    }

    public static Utente amministratore(long id, String username) {
        Utente u = utente(id, username);
        u.setAmministratore(true);
        return u;
    }

    public static Recensione recensione(long id, Utente autore) {
        Recensione r = new Recensione();
        ReflectionTestUtils.setField(r, "id", id);
        r.setAutore(autore);
        r.setTitolo("Titolo");
        r.setTesto("Testo della recensione");
        r.setValutazione(4);
        return r;
    }

    public static Commento commento(long id, Utente autore, Recensione recensione) {
        Commento c = new Commento();
        ReflectionTestUtils.setField(c, "id", id);
        c.setAutore(autore);
        c.setRecensione(recensione);
        c.setTesto("Testo del commento");
        recensione.getCommenti().add(c);
        return c;
    }

    public static Playlist playlist(long id, Utente autore, String titolo) {
        Playlist p = new Playlist();
        ReflectionTestUtils.setField(p, "id", id);
        p.setAutore(autore);
        p.setTitolo(titolo);
        return p;
    }

    public static void impostaId(Object entita, long id) {
        ReflectionTestUtils.setField(entita, "id", id);
    }
}
