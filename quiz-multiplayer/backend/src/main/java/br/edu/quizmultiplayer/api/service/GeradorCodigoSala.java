package br.edu.quizmultiplayer.api.service;

import java.security.SecureRandom;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Gera códigos curtos de sala, sem caracteres ambíguos (0/O, 1/I). */
@Component
public class GeradorCodigoSala {

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    public static final int TAMANHO = 6;

    private final SecureRandom random = new SecureRandom();

    public String gerar() {
        StringBuilder codigo = new StringBuilder(TAMANHO);
        for (int i = 0; i < TAMANHO; i++) {
            codigo.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }

    public static String normalizar(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
    }
}
