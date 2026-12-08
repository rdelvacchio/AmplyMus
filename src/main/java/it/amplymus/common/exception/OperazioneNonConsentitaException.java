package it.amplymus.common.exception;

/**
 * Regola di business violata o permesso mancante: recensione già presente, follow di se stessi,
 * modifica di un contenuto altrui, richiesta di verifica già in attesa, username già in uso...
 */
public class OperazioneNonConsentitaException extends RuntimeException {
    public OperazioneNonConsentitaException(String messaggio) {
        super(messaggio);
    }
}
