package it.amplymus.social.controller;

import it.amplymus.social.service.SocialService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/** Segui / smetti di seguire: dalla sezione Scopri si torna in home, dal profilo al profilo. */
class SeguiDaScopriTest {

    private final SocialService social = mock(SocialService.class);
    private final SocialController controller = new SocialController(social);
    private final Authentication luca = new UsernamePasswordAuthenticationToken("luca.moretti", null);

    @Test
    void seguiDaScopriTornaInHome() {
        assertEquals("redirect:/#scopri",
                controller.segui("giulia.rossi", luca, new RedirectAttributesModelMap(), "scopri"));
        verify(social).follow("luca.moretti", "giulia.rossi");
    }

    @Test
    void seguiDalProfiloTornaAlProfilo() {
        assertEquals("redirect:/profilo/giulia.rossi",
                controller.segui("giulia.rossi", luca, new RedirectAttributesModelMap(), null));
    }

    @Test
    void smettiDaScopriTornaInHome() {
        assertEquals("redirect:/#scopri", controller.smetti("giulia.rossi", luca, "scopri"));
        verify(social).unfollow("luca.moretti", "giulia.rossi");
    }

    @Test
    void smettiDalProfiloTornaAlProfilo() {
        assertEquals("redirect:/profilo/giulia.rossi", controller.smetti("giulia.rossi", luca, null));
    }
}
