package br.edu.quizmultiplayer.api.security;

import br.edu.quizmultiplayer.api.domain.SegredoArmazenado;
import br.edu.quizmultiplayer.api.repository.SegredoRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Fornece o segredo que assina os tokens JWT. Na primeira inicialização, gera um segredo
 * aleatório, criptografa com a chave mestra e grava no banco; nas seguintes, lê e
 * descriptografa o que já está lá. Assim o segredo nunca aparece no código, no repositório
 * nem legível no banco, e os logins continuam valendo depois de reiniciar a API.
 */
@Component
public class GerenciadorSegredoJwt {

    static final String NOME = "jwt";
    /** 256 bits: o tamanho que o HMAC-SHA256 pede. */
    static final int TAMANHO_SEGREDO_BYTES = 32;

    private static final Logger log = LoggerFactory.getLogger(GerenciadorSegredoJwt.class);

    private final SegredoRepository repository;
    private final CriptografiaAes criptografia;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public GerenciadorSegredoJwt(SegredoRepository repository, CriptografiaAes criptografia, Clock clock) {
        this.repository = repository;
        this.criptografia = criptografia;
        this.clock = clock;
    }

    public byte[] obterSegredo() {
        return repository.findById(NOME)
                .map(segredo -> criptografia.descriptografar(segredo.getValorCriptografado()))
                .orElseGet(this::gerarEGravar);
    }

    private byte[] gerarEGravar() {
        byte[] segredo = new byte[TAMANHO_SEGREDO_BYTES];
        random.nextBytes(segredo);
        try {
            repository.saveAndFlush(new SegredoArmazenado(NOME, criptografia.criptografar(segredo), Instant.now(clock)));
            log.info("Segredo do JWT gerado e gravado criptografado no banco.");
            return segredo;
        } catch (DataIntegrityViolationException e) {
            // Outra instância da API gravou o segredo ao mesmo tempo: usa o dela.
            return repository.findById(NOME)
                    .map(existente -> criptografia.descriptografar(existente.getValorCriptografado()))
                    .orElseThrow(() -> e);
        }
    }
}
