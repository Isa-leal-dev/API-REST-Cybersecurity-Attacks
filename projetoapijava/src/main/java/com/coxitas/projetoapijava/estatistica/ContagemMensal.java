package com.coxitas.projetoapijava.estatistica;

import java.time.LocalDateTime;

/**
 * Ataques de um mês (série temporal do painel).
 *
 * @param mes            ano e mês no formato {@code yyyy-MM}
 * @param total          quantidade de ataques no mês
 * @param severidadeAlta quantidade com severidade ALTO no mês
 * @param ultimoRegistro data/hora do último ataque do mês (mostra se o mês está incompleto no dataset)
 */
public record ContagemMensal(String mes, long total, long severidadeAlta, LocalDateTime ultimoRegistro) {
}
