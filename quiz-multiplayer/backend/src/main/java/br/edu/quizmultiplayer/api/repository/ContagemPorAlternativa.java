package br.edu.quizmultiplayer.api.repository;

/** Projeção com quantas respostas cada alternativa recebeu em uma sala. */
public interface ContagemPorAlternativa {

    Long getAlternativaId();

    Long getTotal();
}
