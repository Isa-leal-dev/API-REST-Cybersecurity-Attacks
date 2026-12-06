package com.coxitas.projetoapijava.relatorio;

import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import jakarta.validation.constraints.NotNull;

/** Corpo do POST /api/relatorios. O filtro é opcional (sem filtro = todos os ataques ativos). */
public record SolicitacaoRelatorio(@NotNull(message = "{validacao.obrigatorio}") TipoRelatorio tipo,
                                   FiltroAtaque filtro) {

    public FiltroAtaque filtroOuVazio() {
        return filtro == null ? FiltroAtaque.vazio() : filtro;
    }
}
