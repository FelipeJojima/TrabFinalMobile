package br.edu.quizmultiplayer.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

/** Em produção, a conta de demonstração (senha pública) não pode ser criada. */
@SpringBootTest(properties = "app.jwt.secret=segredo-de-teste-do-perfil-de-producao-123")
@ActiveProfiles("prod")
class DadosIniciaisPerfilTest {

    @Autowired
    private ApplicationContext contexto;

    @Test
    void dadosDeDemonstracaoDesligadosForaDoPerfilDev() {
        assertThat(contexto.getBeanNamesForType(DadosIniciais.class)).isEmpty();
    }
}
