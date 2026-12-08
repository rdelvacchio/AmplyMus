package it.amplymus.recensioni.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Form usato sia per Scrivi sia per Modifica recensione. Tipo e idAPI arrivano dall'URL. */
public class RecensioneForm {


    @NotBlank @Size(max = 100)
    private String titolo;

    @NotBlank @Size(max = 2000)
    private String testo;

    @Min(1) @Max(5)
    private int valutazione;

    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo; }
    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
    public int getValutazione() { return valutazione; }
    public void setValutazione(int valutazione) { this.valutazione = valutazione; }
}
