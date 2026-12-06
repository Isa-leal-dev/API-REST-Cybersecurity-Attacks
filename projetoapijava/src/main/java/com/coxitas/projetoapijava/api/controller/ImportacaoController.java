package com.coxitas.projetoapijava.api.controller;

import com.coxitas.projetoapijava.config.ImportacaoProperties;
import com.coxitas.projetoapijava.service.ErroImportacao;
import com.coxitas.projetoapijava.service.ImportacaoCsvService;
import com.coxitas.projetoapijava.service.ResultadoImportacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.util.List;

/** Integração com o Projeto 1: dispara a importação (idempotente) do CSV configurado. */
@RestController
@RequestMapping("/api/importacao")
@Tag(name = "Importação (Projeto 1)")
public class ImportacaoController {

    private final ImportacaoCsvService importacao;
    private final ImportacaoProperties properties;

    public ImportacaoController(ImportacaoCsvService importacao, ImportacaoProperties properties) {
        this.importacao = importacao;
        this.properties = properties;
    }

    public record ImportacaoResponse(String arquivo, long lidos, long importados, long duplicados, long rejeitados,
                                     boolean concluida, String mensagemFalha, String relatorioErros, long duracaoMs,
                                     List<ErroImportacao> erros) {

        static ImportacaoResponse de(ResultadoImportacao r) {
            return new ImportacaoResponse(r.arquivo().toString(), r.lidos(), r.importados(), r.duplicados(),
                    r.rejeitados(), r.concluida(), r.mensagemFalha(),
                    r.relatorioErros() == null ? null : r.relatorioErros().toString(), r.duracao().toMillis(),
                    r.erros().stream().limit(50).toList());
        }
    }

    @PostMapping
    @Operation(summary = "Importa o CSV configurado em app.importacao.arquivo (ADMIN). Reexecutar não duplica dados.")
    public ImportacaoResponse importar() {
        return ImportacaoResponse.de(importacao.importar(Path.of(properties.arquivo())));
    }
}
