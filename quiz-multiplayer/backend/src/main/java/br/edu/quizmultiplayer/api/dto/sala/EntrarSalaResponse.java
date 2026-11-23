package br.edu.quizmultiplayer.api.dto.sala;

/** O token devolvido aqui deve ser enviado no cabeçalho X-Jogador-Token. */
public record EntrarSalaResponse(Long jogadorId, String apelido, String token, String codigo) {
}
