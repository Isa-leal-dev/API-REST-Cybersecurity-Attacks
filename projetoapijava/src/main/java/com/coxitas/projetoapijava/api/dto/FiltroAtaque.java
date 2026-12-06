package com.coxitas.projetoapijava.api.dto;

import com.coxitas.projetoapijava.model.enums.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Filtros combináveis (todos opcionais; os informados são combinados com AND).
 * Campos de lista aceitam vários valores (OR dentro do mesmo campo), ex.: {@code ?tipoAtaque=DDOS&tipoAtaque=MALWARE}.
 */
public record FiltroAtaque(
        @Schema(description = "Um ou mais tipos de ataque") List<TipoAtaque> tipoAtaque,
        @Schema(description = "Um ou mais níveis de severidade") List<NivelSeveridade> nivelSeveridade,
        @Schema(description = "Um ou mais protocolos") List<Protocolo> protocolo,
        @Schema(description = "Uma ou mais ações tomadas") List<AcaoTomada> acaoTomada,
        @Schema(description = "Um ou mais tipos de tráfego") List<TipoTrafego> tipoTrafego,
        @Schema(description = "Uma ou mais origens de log") List<OrigemLog> origemLog,
        @Schema(description = "IP de origem (ou prefixo, ex.: 192.168.)") String ipOrigem,
        @Schema(description = "IP de destino (ou prefixo)") String ipDestino,
        @Schema(description = "Segmento de rede exato, ex.: Segment A") String segmentoRede,
        @Schema(description = "Texto contido em usuário, dispositivo, geolocalização ou payload") String texto,
        @Schema(description = "Data/hora mínima (ISO 8601)", example = "2023-01-01T00:00:00")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataInicio,
        @Schema(description = "Data/hora máxima (ISO 8601)", example = "2023-12-31T23:59:59")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataFim,
        @Schema(description = "Pontuação de anomalia mínima (0-100)") Double pontuacaoMin,
        @Schema(description = "Pontuação de anomalia máxima (0-100)") Double pontuacaoMax,
        @Schema(description = "ATIVOS (padrão), EXCLUIDOS ou TODOS") Situacao situacao) {

    public static FiltroAtaque vazio() {
        return new FiltroAtaque(null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null);
    }

    public Situacao situacaoOuPadrao() {
        return situacao == null ? Situacao.ATIVOS : situacao;
    }
}
