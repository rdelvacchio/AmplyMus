package it.amplymus.recensioni.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Form usato sia per Scrivi sia per Modifica recensione. Tipo e idAPI arrivano dall'URL. */
public class RecensioneForm {


    @NotBlank(message = "Dai un titolo alla recensione") @Size(max = 100, message = "Al massimo 100 caratteri")
    private String titolo;

    @NotBlank(message = "Scrivi il testo della recensione") @Size(max = 2000, message = "Al massimo 2000 caratteri")
    private String testo;

    @Min(value = 1, message = "Scegli un voto da 1 a 5 stelle") @Max(value = 5, message = "Scegli un voto da 1 a 5 stelle")
    private int valutazione;

    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo; }
    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
    public int getValutazione() { return valutazione; }
    public void setValutazione(int valutazione) { this.valutazione = valutazione; }
}
