package br.edu.quizmultiplayer.api.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Quiz Multiplayer API",
        version = "1.0.0",
        description = "API REST do jogo de perguntas e respostas em tempo real. "
                + "Use /api/auth/login para obter o JWT do anfitrião e clique em Authorize. "
                + "Jogadores se identificam pelo cabeçalho X-Jogador-Token."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
