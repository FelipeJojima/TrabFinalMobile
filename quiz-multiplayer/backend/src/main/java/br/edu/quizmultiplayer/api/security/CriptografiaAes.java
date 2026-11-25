package br.edu.quizmultiplayer.api.security;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Criptografia simétrica com AES-256 no modo GCM, que além de esconder o conteúdo detecta
 * qualquer alteração no valor guardado. A chave mestra vem da configuração (variável
 * CHAVE_MESTRA) e nunca é gravada no banco.
 *
 * <p>Formato do valor criptografado, em Base64: os 12 bytes do IV seguidos do conteúdo
 * cifrado com a etiqueta de autenticação. O IV não é secreto, mas precisa ser novo a cada
 * criptografia, por isso é sorteado e guardado junto.
 */
@Component
public class CriptografiaAes {

    private static final String ALGORITMO = "AES/GCM/NoPadding";
    private static final int TAMANHO_CHAVE_BYTES = 32;
    private static final int TAMANHO_IV_BYTES = 12;
    private static final int TAMANHO_ETIQUETA_BITS = 128;
    private static final String COMO_GERAR_A_CHAVE =
            "Defina CHAVE_MESTRA com 32 bytes aleatórios em Base64 (por exemplo, gerados com: openssl rand -base64 32).";

    private final SecretKeySpec chave;
    private final SecureRandom random = new SecureRandom();

    public CriptografiaAes(@Value("${app.seguranca.chave-mestra}") String chaveMestraBase64) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(chaveMestraBase64 == null ? "" : chaveMestraBase64.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("A chave mestra não está em Base64. " + COMO_GERAR_A_CHAVE, e);
        }
        if (bytes.length != TAMANHO_CHAVE_BYTES) {
            // Falha na inicialização em vez de rodar com uma chave ausente ou fraca.
            throw new IllegalStateException("A chave mestra deve ter exatamente 32 bytes. " + COMO_GERAR_A_CHAVE);
        }
        this.chave = new SecretKeySpec(bytes, "AES");
    }

    public String criptografar(byte[] conteudo) {
        byte[] iv = new byte[TAMANHO_IV_BYTES];
        random.nextBytes(iv);
        byte[] cifrado = executar(Cipher.ENCRYPT_MODE, iv, conteudo);
        byte[] ivECifrado = ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
        return Base64.getEncoder().encodeToString(ivECifrado);
    }

    public byte[] descriptografar(String valorCriptografado) {
        byte[] ivECifrado;
        try {
            ivECifrado = Base64.getDecoder().decode(valorCriptografado);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("O valor criptografado não está em Base64.", e);
        }
        if (ivECifrado.length <= TAMANHO_IV_BYTES) {
            throw new IllegalStateException("O valor criptografado está incompleto.");
        }
        byte[] iv = Arrays.copyOfRange(ivECifrado, 0, TAMANHO_IV_BYTES);
        byte[] cifrado = Arrays.copyOfRange(ivECifrado, TAMANHO_IV_BYTES, ivECifrado.length);
        return executar(Cipher.DECRYPT_MODE, iv, cifrado);
    }

    private byte[] executar(int modo, byte[] iv, byte[] dados) {
        try {
            Cipher cifra = Cipher.getInstance(ALGORITMO);
            cifra.init(modo, chave, new GCMParameterSpec(TAMANHO_ETIQUETA_BITS, iv));
            return cifra.doFinal(dados);
        } catch (AEADBadTagException e) {
            throw new IllegalStateException("Não foi possível descriptografar: o valor foi alterado ou a chave mestra "
                    + "é diferente da que foi usada para criptografá-lo.", e);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha na criptografia AES.", e);
        }
    }
}
