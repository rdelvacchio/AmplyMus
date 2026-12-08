package it.amplymus.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Client HTTP verso l'API pubblica di Deezer. URL e timeout stanno in application.properties:
 *   deezer.base-url=https://api.deezer.com
 *   deezer.timeout=3s
 * Il timeout e' importante: se Deezer non risponde, dopo 3 secondi DeezerAdapter
 * lancia ServizioEsternoNonDisponibileException invece di bloccare la pagina.
 */
@Configuration
public class DeezerConfig {

    @Bean
    public RestClient deezerRestClient(@Value("${deezer.base-url:https://api.deezer.com}") String baseUrl,
                                       @Value("${deezer.timeout:3s}") Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }
}
