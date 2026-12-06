package com.coxitas.projetoapijava.estatistica;

/**
 * Uma linha de estatística agrupada.
 *
 * @param valor          valor do grupo (ex.: "DDOS", "TCP", "Segment A")
 * @param total          quantidade de ataques no grupo
 * @param percentual     participação no total filtrado (0-100, 2 casas)
 * @param pontuacaoMedia média da pontuação de anomalia no grupo
 */
public record ContagemGrupo(String valor, long total, double percentual, Double pontuacaoMedia) {
}
