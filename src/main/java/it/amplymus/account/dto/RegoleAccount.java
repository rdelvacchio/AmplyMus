package it.amplymus.account.dto;

/**
 * Regole di validazione dei dati dell'account, in un solo posto
 * (le usano RegistrazioneForm e ModificaProfiloForm con @Pattern).
 */
public final class RegoleAccount {

    private RegoleAccount() { }

    /** Lettere, numeri, punto e underscore; da 3 a 30 caratteri. */
    public static final String USERNAME = "^[A-Za-z0-9._]{3,30}$";
    public static final String MSG_USERNAME =
            "Da 3 a 30 caratteri: solo lettere, numeri, punto e underscore (niente spazi)";

    /** nome@dominio.estensione (l'@Email standard accetta anche "mario@localhost"). */
    public static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}$";
    public static final String MSG_EMAIL = "Inserisci un'email valida, ad esempio nome@gmail.com";

    /** Almeno 8 caratteri con una minuscola, una maiuscola, un numero e un simbolo; niente spazi. */
    public static final String PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,64}$";
    public static final String MSG_PASSWORD =
            "Almeno 8 caratteri, con una lettera minuscola, una maiuscola, un numero e un simbolo (es. ! ? @ #)";
}
