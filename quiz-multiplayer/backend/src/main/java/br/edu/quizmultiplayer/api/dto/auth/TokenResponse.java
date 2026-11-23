package br.edu.quizmultiplayer.api.dto.auth;

public record TokenResponse(String token, Long usuarioId, String nome) {
}
