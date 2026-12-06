package com.coxitas.projetoapijava.api.controller;

import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import com.coxitas.projetoapijava.estatistica.ContagemGrupo;
import com.coxitas.projetoapijava.estatistica.ContagemMensal;
import com.coxitas.projetoapijava.estatistica.Dimensao;
import com.coxitas.projetoapijava.estatistica.EstatisticaService;
import com.coxitas.projetoapijava.estatistica.EstatisticaTipoAtaque;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Etapa 05: estatísticas (GROUP BY no banco), aceitando os mesmos filtros da listagem. */
@RestController
@RequestMapping("/api/estatisticas")
@Tag(name = "Estatísticas")
public class EstatisticaController {

    private final EstatisticaService service;

    public EstatisticaController(EstatisticaService service) {
        this.service = service;
    }

    @GetMapping("/tipos-ataque")
    @Operation(summary = "Totais, percentuais, pontuação e severidade por tipo de ataque")
    public List<EstatisticaTipoAtaque> porTipoAtaque(@ParameterObject FiltroAtaque filtro) {
        return service.porTipoAtaque(filtro);
    }

    @GetMapping("/por-mes")
    @Operation(summary = "Ataques por mês (yyyy-MM), com quantos são de severidade alta")
    public List<ContagemMensal> porMes(@ParameterObject FiltroAtaque filtro) {
        return service.porMes(filtro);
    }

    @GetMapping
    @Operation(summary = "Contagem agrupada por um campo (?agruparPor=PROTOCOLO, NIVEL_SEVERIDADE...)")
    public List<ContagemGrupo> agrupar(@RequestParam(defaultValue = "TIPO_ATAQUE") Dimensao agruparPor,
                                       @ParameterObject FiltroAtaque filtro) {
        return service.agrupar(agruparPor, filtro);
    }
}
