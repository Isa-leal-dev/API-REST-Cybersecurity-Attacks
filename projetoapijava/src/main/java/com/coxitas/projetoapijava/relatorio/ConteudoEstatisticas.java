package com.coxitas.projetoapijava.relatorio;

import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import com.coxitas.projetoapijava.estatistica.ContagemGrupo;
import com.coxitas.projetoapijava.estatistica.Dimensao;
import com.coxitas.projetoapijava.estatistica.EstatisticaTipoAtaque;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Conteúdo do relatório ESTATISTICAS (gravado em JSON). */
public record ConteudoEstatisticas(LocalDateTime geradoEm, FiltroAtaque filtro, long totalAtaques,
                                   List<EstatisticaTipoAtaque> porTipoAtaque,
                                   Map<Dimensao, List<ContagemGrupo>> agrupamentos) {
}
