package it.amplymus.catalogo.service;

import it.amplymus.account.dto.UtenteDto;
import it.amplymus.account.service.AccountService;
import it.amplymus.catalogo.dao.AlbumDAO;
import it.amplymus.catalogo.dto.ContenutoDto;
import it.amplymus.catalogo.dao.ArtistaDAO;
import it.amplymus.catalogo.dao.BranoDAO;
import it.amplymus.catalogo.model.Album;
import it.amplymus.catalogo.model.Artista;
import it.amplymus.catalogo.model.Brano;
import it.amplymus.catalogo.model.ContenutoAPI;
import it.amplymus.common.enums.TipoContenuto;
import it.amplymus.common.exception.RisorsaNonTrovataException;
import it.amplymus.common.exception.ServizioEsternoNonDisponibileException;
import it.amplymus.integrazioneapi.service.IntegrazioneAPIService;
import it.amplymus.integrazioneapi.dto.AlbumDto;
import it.amplymus.integrazioneapi.dto.ArtistaDto;
import it.amplymus.integrazioneapi.dto.BranoDto;
import it.amplymus.integrazioneapi.dto.RisultatiRicercaDto;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * FACADE: unico punto di accesso al catalogo musicale.
 * I client (CatalogoController, RecensioniServiceImpl, VerificatoServiceImpl) non conoscono
 * IntegrazioneAPIService, i DAO di Artista/Album/Brano ne' AccountService: parlano solo con questa classe.
 */
@Service
public class CatalogoServiceImpl implements CatalogoService {

    private final IntegrazioneAPIService integrazioneAPI;
    private final AccountService accountService;
    private final ArtistaDAO artistaDAO;
    private final AlbumDAO albumDAO;
    private final BranoDAO branoDAO;

    /** Titolo/artista/immagine gia' chiesti a Deezer (chiave "ALBUM:6237061"). Titoli e copertine non cambiano. */
    private final Map<String, ContenutoDto> descrizioni = new ConcurrentHashMap<>();

    /** {@code @Lazy} su AccountService: AccountServiceImpl usa a sua volta CatalogoService (eliminazione account). */
    public CatalogoServiceImpl(IntegrazioneAPIService integrazioneAPI, @Lazy AccountService accountService,
                               ArtistaDAO artistaDAO, AlbumDAO albumDAO, BranoDAO branoDAO) {
        this.integrazioneAPI = integrazioneAPI;
        this.accountService = accountService;
        this.artistaDAO = artistaDAO;
        this.albumDAO = albumDAO;
        this.branoDAO = branoDAO;
    }

    @Override
    public RisultatiRicercaDto ricercaContenuti(String titolo) {
        if (titolo == null || titolo.isBlank()) {
            return new RisultatiRicercaDto(List.of(), List.of(), List.of());
        }
        return integrazioneAPI.cercaContenuti(titolo.strip());
    }

    @Override
    public List<UtenteDto> ricercaUtenti(String username) {
        if (username == null || username.isBlank()) return List.of();
        return accountService.cercaPerUsername(username);
    }

    @Override
    public ArtistaDto consultaInfoArtista(String idApi) {
        return integrazioneAPI.recuperaInfoArtista(controllaId(idApi).toString());
    }

    @Override
    public AlbumDto consultaInfoAlbum(String idApi) {
        return integrazioneAPI.recuperaInfoAlbum(controllaId(idApi).toString());
    }

    /** Deezer non da' i generi di un brano: li prendiamo dal suo album. */
    @Override
    public BranoDto consultaInfoBrano(String idApi) {
        BranoDto b = integrazioneAPI.recuperaInfoBrano(controllaId(idApi).toString());
        if (b.idApiAlbum() == null || !b.generi().isEmpty()) return b;
        List<String> generi = integrazioneAPI.recuperaInfoAlbum(b.idApiAlbum()).generi();
        return new BranoDto(b.idApi(), b.titolo(), b.idApiArtista(), b.nomeArtista(),
                b.idApiAlbum(), b.titoloAlbum(), b.copertinaUrl(), b.durataSecondi(), b.anteprimaUrl(), generi);
    }

    @Override
    public String ascoltaAnteprima(String idApiBrano) {
        return integrazioneAPI.recuperaAnteprima(controllaId(idApiBrano).toString());
    }

    /**
     * Nel database si salva un contenuto solo quando serve (recensione, preferito, playlist).
     * Se non c'e' ancora, prima si controlla su Deezer che l'id esista davvero (altrimenti 404).
     */
    @Override
    @Transactional
    public ContenutoAPI ottieniOCrea(TipoContenuto tipo, String idApi) {
        Long id = controllaId(idApi);
        return switch (tipo) {
            case ARTISTA -> artistaDAO.findById(id).orElseGet(() -> {
                integrazioneAPI.recuperaInfoArtista(id.toString());
                return artistaDAO.save(new Artista(id));
            });
            case ALBUM -> albumDAO.findById(id).orElseGet(() -> {
                integrazioneAPI.recuperaInfoAlbum(id.toString());
                return albumDAO.save(new Album(id));
            });
            case BRANO -> branoDAO.findById(id).orElseGet(() -> {
                integrazioneAPI.recuperaInfoBrano(id.toString());
                return branoDAO.save(new Brano(id));
            });
        };
    }

    @Override
    @Transactional
    public void eliminaContenutiInutilizzati() {
        artistaDAO.eliminaInutilizzati();
        albumDAO.eliminaInutilizzati();
        branoDAO.eliminaInutilizzati();
    }

    @Override
    public ContenutoDto descriviContenuto(ContenutoAPI contenuto) {
        return descriviContenuto(contenuto.getTipo(), String.valueOf(contenuto.getIdApi()));
    }

    @Override
    public ContenutoDto descriviContenuto(TipoContenuto tipo, String idApi) {
        String chiave = tipo + ":" + idApi;
        ContenutoDto giaNoto = descrizioni.get(chiave);
        if (giaNoto != null) return giaNoto;
        try {
            ContenutoDto dto = switch (tipo) {
                case ARTISTA -> {
                    ArtistaDto a = integrazioneAPI.recuperaInfoArtista(idApi);
                    yield new ContenutoDto(tipo, idApi, a.nome(), null, a.immagineUrl());
                }
                case ALBUM -> {
                    AlbumDto a = integrazioneAPI.recuperaInfoAlbum(idApi);
                    yield new ContenutoDto(tipo, idApi, a.titolo(), a.nomeArtista(), a.copertinaUrl());
                }
                case BRANO -> {
                    BranoDto b = integrazioneAPI.recuperaInfoBrano(idApi);
                    yield new ContenutoDto(tipo, idApi, b.titolo(), b.nomeArtista(), b.copertinaUrl());
                }
            };
            descrizioni.put(chiave, dto);
            return dto;
        } catch (ServizioEsternoNonDisponibileException | RisorsaNonTrovataException e) {
            // la pagina si vede lo stesso; non lo mettiamo in memoria cosi' la prossima volta si riprova
            return new ContenutoDto(tipo, idApi, "Contenuto non disponibile", null, null);
        }
    }

    /** Gli id Deezer sono numeri positivi: "/album/abc" diventa una pagina 404, non un errore 500. */
    private static Long controllaId(String idApi) {
        try {
            long id = Long.parseLong(idApi.strip());
            if (id > 0) return id;
        } catch (NumberFormatException | NullPointerException e) {
            // cade sotto
        }
        throw new RisorsaNonTrovataException("Id non valido: " + idApi);
    }
}
