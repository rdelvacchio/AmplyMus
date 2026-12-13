package it.amplymus.recensioni.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Form usato sia per Scrivi sia per Modifica recensione. Tipo e idAPI arrivano dall'URL.
 * Titolo e testo vengono ripuliti dagli spazi iniziali e finali: un campo fatto di soli spazi
 * risulta vuoto e la lunghezza si conta sul testo ripulito.
 */
public class RecensioneForm {

    public static final int TITOLO_MAX = 100;
    public static final int TESTO_MAX = 2000;

    @NotBlank(message = "Dai un titolo alla recensione")
    @Size(max = TITOLO_MAX, message = "Il titolo puo' avere al massimo 100 caratteri")
    private String titolo;

    @NotBlank(message = "Scrivi il testo della recensione")
    @Size(max = TESTO_MAX, message = "Il testo puo' avere al massimo 2000 caratteri")
    private String testo;

    @Min(value = 1, message = "Scegli un voto da 1 a 5 stelle") @Max(value = 5, message = "Scegli un voto da 1 a 5 stelle")
    private int valutazione;

    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo == null ? null : titolo.strip(); }
    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo == null ? null : testo.strip(); }
    public int getValutazione() { return valutazione; }
    public void setValutazione(int valutazione) { this.valutazione = valutazione; }
}
