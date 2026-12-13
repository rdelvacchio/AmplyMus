package it.amplymus.catalogo.controller;

import it.amplymus.catalogo.service.CatalogoService;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.recensioni.service.RecensioniService;
import it.amplymus.verificato.service.VerificatoService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Comparator;
import java.util.List;

/**
 * Ricerca e schede dei contenuti (artista, album, brano).
 * Ogni scheda mostra anche le recensioni del contenuto e il form per scriverne una.
 */
@Controller
public class CatalogoController {

    private final CatalogoService catalogoService;
    private final RecensioniService recensioniService;
    private final VerificatoService verificatoService;

    public CatalogoController(CatalogoService catalogoService, RecensioniService recensioniService,
                              VerificatoService verificatoService) {
        this.catalogoService = catalogoService;
        this.recensioniService = recensioniService;
        this.verificatoService = verificatoService;
    }

    /**
     * Ricerca con filtro: tipo=musica (artisti, album, brani) oppure tipo=utenti.
     * Se la ricerca e' stata inviata vuota (o con soli spazi), la pagina chiede di scrivere almeno un carattere;
     * oltre i 100 caratteri non si cerca e la pagina lo segnala.
     */
    @GetMapping("/ricerca")
    public String ricerca(@RequestParam(name = "q", required = false) String q,
                          @RequestParam(name = "tipo", defaultValue = "musica") String tipo, Model model) {
        String testo = q == null ? "" : q.strip();
        String tipoRicerca = tipo.equals("utenti") ? "utenti" : "musica";
        model.addAttribute("paginaAttiva", "esplora");
        model.addAttribute("q", testo);
        model.addAttribute("tipoRicerca", tipoRicerca);
        boolean vuota = q != null && testo.isEmpty();
        boolean troppoLunga = testo.length() > CatalogoService.RICERCA_MAX;
        model.addAttribute("ricercaVuota", vuota);
        model.addAttribute("ricercaTroppoLunga", troppoLunga);
        if (!testo.isEmpty() && !troppoLunga) {
            if (tipoRicerca.equals("utenti")) {
                model.addAttribute("utenti", catalogoService.ricercaUtenti(testo));
            } else {
                model.addAttribute("risultati", catalogoService.ricercaContenuti(testo));
            }
        }
        return "catalogo/ricerca";
    }

    @GetMapping("/artista/{idApi}")
    public String artista(@PathVariable String idApi, @RequestParam(name = "ordina", defaultValue = "recenti") String ordina,
                          Authentication auth, Model model) {
        model.addAttribute("artista", catalogoService.consultaInfoArtista(idApi));
        aggiungiParteComune(model, auth, TipoContenuto.ARTISTA, idApi, ordina);
        return "catalogo/artista";
    }

    @GetMapping("/album/{idApi}")
    public String album(@PathVariable String idApi, @RequestParam(name = "ordina", defaultValue = "recenti") String ordina,
                        Authentication auth, Model model) {
        model.addAttribute("album", catalogoService.consultaInfoAlbum(idApi));
        aggiungiParteComune(model, auth, TipoContenuto.ALBUM, idApi, ordina);
        return "catalogo/album";
    }

    @GetMapping("/brano/{idApi}")
    public String brano(@PathVariable String idApi, @RequestParam(name = "ordina", defaultValue = "recenti") String ordina,
                        Authentication auth, Model model) {
        BranoDto brano = catalogoService.consultaInfoBrano(idApi);
        model.addAttribute("brano", brano);
        aggiungiParteComune(model, auth, TipoContenuto.BRANO, idApi, ordina);
        if (auth != null && Boolean.TRUE.equals(model.getAttribute("verificatoCorrente"))) {
            model.addAttribute("miePlaylist", verificatoService.consultaPlaylist(auth.getName()));
        }
        return "catalogo/brano";
    }

    /** Parte comune alle tre schede: recensioni ordinate, voto medio, form, preferito. */
    private void aggiungiParteComune(Model model, Authentication auth, TipoContenuto tipo, String idApi, String ordina) {
        String usernameCorrente = auth != null ? auth.getName() : null;
        List<RecensioneDto> recensioni = recensioniService.consultaRecensioni(tipo, idApi, usernameCorrente);
        Comparator<RecensioneDto> ordine = ordina.equals("apprezzate")
                ? Comparator.comparingLong(RecensioneDto::numeroLike).reversed()
                : Comparator.comparing(RecensioneDto::data).reversed();

        model.addAttribute("tipo", tipo.name().toLowerCase());
        model.addAttribute("idApi", idApi);
        model.addAttribute("recensioni", recensioni.stream().sorted(ordine).toList());
        model.addAttribute("ordina", ordina);
        model.addAttribute("media", recensioni.stream().mapToInt(RecensioneDto::valutazione).average().orElse(0));
        model.addAttribute("miaRecensione", recensioniService.idRecensioneDi(usernameCorrente, tipo, idApi));
        model.addAttribute("preferito", verificatoService.isPreferito(usernameCorrente, tipo, idApi));
    }
}
