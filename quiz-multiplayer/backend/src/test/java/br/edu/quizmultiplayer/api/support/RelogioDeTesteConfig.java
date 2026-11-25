package br.edu.quizmultiplayer.api.support;

import java.time.Instant;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Substitui o relógio da aplicação por um que só anda quando o teste manda. */
@TestConfiguration
public class RelogioDeTesteConfig {

    @Bean
    @Primary
    public RelogioAjustavel relogioAjustavel() {
        return new RelogioAjustavel(Instant.now());
    }
}
