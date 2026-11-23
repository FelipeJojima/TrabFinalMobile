package br.edu.quizmultiplayer.api.dto.sala;

/** totalRespostas só é preenchido depois que a pergunta é encerrada. */
public record AlternativaPartidaResponse(Long id, String texto, Long totalRespostas) {
}
