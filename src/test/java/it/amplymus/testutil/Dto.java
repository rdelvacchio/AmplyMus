package it.amplymus.testutil;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.recensioni.dto.CommentoDto;
import it.amplymus.recensioni.dto.RecensioneDto;
import it.amplymus.social.dto.ProfiloDto;
import it.amplymus.social.dto.SegnalazioneDto;
import it.amplymus.verificato.dto.PlaylistDto;
import it.amplymus.verificato.dto.RichiestaVerificaDto;
import it.amplymus.verificato.dto.StatisticheDto;

import java.time.LocalDateTime;
import java.util.List;

/** DTO di esempio per i test dei controller (le pagine Thymeleaf vengono davvero generate). */
public final class Dto {

    public static final LocalDateTime DATA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private Dto() { }

    public static ContenutoDto contenuto() {
        return new ContenutoDto(TipoContenuto.ALBUM, "6575789", "Random Access Memories", "Daft Punk", "img.jpg");
    }

    public static RecensioneDto recensione(Long id, String autore, int voto, long like, LocalDateTime data) {
        return new RecensioneDto(id, "Titolo " + id, "Testo " + id, voto, data, autore, false,
                contenuto(), like, 0, false);
    }

    public static RecensioneDto recensione(Long id, String autore) {
        return recensione(id, autore, 4, 0, DATA);
    }

    public static CommentoDto commento(Long id, String autore) {
        return new CommentoDto(id, "Commento " + id, DATA, autore, false);
    }

    public static UtenteDto utente(String username, boolean verificato) {
        return new UtenteDto(1L, username, "bio", verificato);
    }

    public static ProfiloDto profilo(String username, boolean verificato, boolean proprio) {
        return new ProfiloDto(utente(username, verificato), List.of(recensione(1L, username)), 2, 3, false, proprio);
    }

    public static BranoDto brano() {
        return new BranoDto("67238735", "Get Lucky", "27", "Daft Punk", "6575789", "Random Access Memories",
                "img.jpg", 369, "anteprima.mp3", List.of("Dance"));
    }

    public static AlbumDto album() {
        return new AlbumDto("6575789", "Random Access Memories", "img.jpg", "27", "Daft Punk",
                List.of("Dance"), List.of(brano()));
    }

    public static ArtistaDto artista() {
        return new ArtistaDto("27", "Daft Punk", "img.jpg", List.of("Dance"), List.of(album()));
    }

    public static PlaylistDto playlist(Long id, String autore) {
        return new PlaylistDto(id, "Estate", autore, 1,
                List.of(new ContenutoDto(TipoContenuto.BRANO, "67238735", "Get Lucky", "Daft Punk", "img.jpg")));
    }

    public static StatisticheDto statistiche() {
        return new StatisticheDto(5, 10, 3);
    }

    public static SegnalazioneDto segnalazione(Long id) {
        return new SegnalazioneDto(id, "Spam", DATA, "luca.moretti", "RECENSIONE", 7L, 7L, "Testo", "marco_bianchi");
    }

    public static RichiestaVerificaDto richiesta(Long id) {
        return new RichiestaVerificaDto(id, "luca.moretti", "Sono un critico", DATA);
    }
}
