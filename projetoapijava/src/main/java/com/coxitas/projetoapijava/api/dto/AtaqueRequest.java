package com.coxitas.projetoapijava.api.dto;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.*;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

/** Corpo das requisições de criação (POST) e atualização (PUT) de um ataque cibernético. */
@Schema(description = "Dados de um ataque cibernético (as 25 colunas do CSV)")
public record AtaqueRequest(
        @Schema(example = "2023-05-30T06:33:58")
        @NotNull(message = "{validacao.obrigatorio}") @PastOrPresent(message = "{validacao.data.futura}")
        LocalDateTime dataHora,

        @Schema(example = "103.216.15.12")
        @NotBlank(message = "{validacao.obrigatorio}") @Pattern(regexp = IPV4, message = "{validacao.ipv4}")
        String ipOrigem,

        @Schema(example = "84.9.164.252")
        @NotBlank(message = "{validacao.obrigatorio}") @Pattern(regexp = IPV4, message = "{validacao.ipv4}")
        String ipDestino,

        @Schema(example = "31225")
        @NotNull(message = "{validacao.obrigatorio}") @Min(value = 0, message = "{validacao.minimo}")
        @Max(value = 65535, message = "{validacao.maximo}")
        Integer portaOrigem,

        @Schema(example = "17616")
        @NotNull(message = "{validacao.obrigatorio}") @Min(value = 0, message = "{validacao.minimo}")
        @Max(value = 65535, message = "{validacao.maximo}")
        Integer portaDestino,

        @NotNull(message = "{validacao.obrigatorio}") Protocolo protocolo,

        @Schema(example = "503")
        @NotNull(message = "{validacao.obrigatorio}") @Min(value = 1, message = "{validacao.minimo}")
        @Max(value = 65535, message = "{validacao.maximo}")
        Integer tamanhoPacote,

        @NotNull(message = "{validacao.obrigatorio}") TipoPacote tipoPacote,
        @NotNull(message = "{validacao.obrigatorio}") TipoTrafego tipoTrafego,

        @Size(max = 1000, message = "{validacao.tamanho}") String dadosPayload,
        @Schema(example = "IoC Detected") @Size(max = 50, message = "{validacao.tamanho}") String indicadoresMalware,

        @Schema(example = "28.67")
        @NotNull(message = "{validacao.obrigatorio}") @DecimalMin(value = "0.0", message = "{validacao.minimo}")
        @DecimalMax(value = "100.0", message = "{validacao.maximo}")
        Double pontuacaoAnomalia,

        @Size(max = 50, message = "{validacao.tamanho}") String alertasAvisos,
        @NotNull(message = "{validacao.obrigatorio}") TipoAtaque tipoAtaque,
        @Schema(example = "Known Pattern B") @Size(max = 50, message = "{validacao.tamanho}") String assinaturaAtaque,
        @NotNull(message = "{validacao.obrigatorio}") AcaoTomada acaoTomada,
        @NotNull(message = "{validacao.obrigatorio}") NivelSeveridade nivelSeveridade,
        @Schema(example = "Reyansh Dugal") @Size(max = 100, message = "{validacao.tamanho}") String informacoesUsuario,
        @Size(max = 500, message = "{validacao.tamanho}") String informacoesDispositivo,
        @Schema(example = "Segment A") @Size(max = 50, message = "{validacao.tamanho}") String segmentoRede,
        @Schema(example = "Jamshedpur, Sikkim") @Size(max = 150, message = "{validacao.tamanho}") String geolocalizacao,
        @Pattern(regexp = IPV4, message = "{validacao.ipv4}") String informacoesProxy,
        @Size(max = 50, message = "{validacao.tamanho}") String logsFirewall,
        @Size(max = 50, message = "{validacao.tamanho}") String alertasIdsIps,
        @NotNull(message = "{validacao.obrigatorio}") OrigemLog origemLog
) {

    static final String IPV4 = "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$";

    public AtaqueCibernetico paraEntidade() {
        return new AtaqueCibernetico(dataHora, ipOrigem, ipDestino, portaOrigem, portaDestino, protocolo,
                tamanhoPacote, tipoPacote, tipoTrafego, vazioParaNulo(dadosPayload), vazioParaNulo(indicadoresMalware),
                pontuacaoAnomalia, vazioParaNulo(alertasAvisos), tipoAtaque, vazioParaNulo(assinaturaAtaque),
                acaoTomada, nivelSeveridade, vazioParaNulo(informacoesUsuario), vazioParaNulo(informacoesDispositivo),
                vazioParaNulo(segmentoRede), vazioParaNulo(geolocalizacao), vazioParaNulo(informacoesProxy),
                vazioParaNulo(logsFirewall), vazioParaNulo(alertasIdsIps), origemLog);
    }

    /** Copia todos os campos para uma entidade existente (atualização completa — PUT). */
    public void aplicarEm(AtaqueCibernetico a) {
        a.setDataHora(dataHora);
        a.setIpOrigem(ipOrigem);
        a.setIpDestino(ipDestino);
        a.setPortaOrigem(portaOrigem);
        a.setPortaDestino(portaDestino);
        a.setProtocolo(protocolo);
        a.setTamanhoPacote(tamanhoPacote);
        a.setTipoPacote(tipoPacote);
        a.setTipoTrafego(tipoTrafego);
        a.setDadosPayload(vazioParaNulo(dadosPayload));
        a.setIndicadoresMalware(vazioParaNulo(indicadoresMalware));
        a.setPontuacaoAnomalia(pontuacaoAnomalia);
        a.setAlertasAvisos(vazioParaNulo(alertasAvisos));
        a.setTipoAtaque(tipoAtaque);
        a.setAssinaturaAtaque(vazioParaNulo(assinaturaAtaque));
        a.setAcaoTomada(acaoTomada);
        a.setNivelSeveridade(nivelSeveridade);
        a.setInformacoesUsuario(vazioParaNulo(informacoesUsuario));
        a.setInformacoesDispositivo(vazioParaNulo(informacoesDispositivo));
        a.setSegmentoRede(vazioParaNulo(segmentoRede));
        a.setGeolocalizacao(vazioParaNulo(geolocalizacao));
        a.setInformacoesProxy(vazioParaNulo(informacoesProxy));
        a.setLogsFirewall(vazioParaNulo(logsFirewall));
        a.setAlertasIdsIps(vazioParaNulo(alertasIdsIps));
        a.setOrigemLog(origemLog);
    }

    private static String vazioParaNulo(String s) {
        return (s == null || s.isBlank()) ? null : s.strip();
    }
}
