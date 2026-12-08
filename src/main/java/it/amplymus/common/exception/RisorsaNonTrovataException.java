package it.amplymus.common.exception;

/** L'elemento richiesto (utente, recensione, commento, playlist...) non esiste. -> pagina 404 */
public class RisorsaNonTrovataException extends RuntimeException {
    public RisorsaNonTrovataException(String messaggio) {
        super(messaggio);
    }
}
