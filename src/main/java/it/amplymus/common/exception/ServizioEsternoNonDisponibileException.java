package it.amplymus.common.exception;

/** Il catalogo musicale esterno non risponde: timeout o errore HTTP. -> pagina 503 */
public class ServizioEsternoNonDisponibileException extends RuntimeException {
    public ServizioEsternoNonDisponibileException(String messaggio, Throwable causa) {
        super(messaggio, causa);
    }
}
