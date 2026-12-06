package com.coxitas.projetoapijava.api.dto;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.*;

import java.time.LocalDateTime;

/** Representação JSON de um ataque cibernético. */
public record AtaqueResponse(
        Long id,
        LocalDateTime dataHora,
        String ipOrigem,
        String ipDestino,
        Integer portaOrigem,
        Integer portaDestino,
        Protocolo protocolo,
        Integer tamanhoPacote,
        TipoPacote tipoPacote,
        TipoTrafego tipoTrafego,
        String dadosPayload,
        String indicadoresMalware,
        Double pontuacaoAnomalia,
        String alertasAvisos,
        TipoAtaque tipoAtaque,
        String assinaturaAtaque,
        AcaoTomada acaoTomada,
        NivelSeveridade nivelSeveridade,
        String informacoesUsuario,
        String informacoesDispositivo,
        String segmentoRede,
        String geolocalizacao,
        String informacoesProxy,
        String logsFirewall,
        String alertasIdsIps,
        OrigemLog origemLog,
        LocalDateTime excluidoEm) {

    public static AtaqueResponse de(AtaqueCibernetico a) {
        return new AtaqueResponse(a.getId(), a.getDataHora(), a.getIpOrigem(), a.getIpDestino(),
                a.getPortaOrigem(), a.getPortaDestino(), a.getProtocolo(), a.getTamanhoPacote(),
                a.getTipoPacote(), a.getTipoTrafego(), a.getDadosPayload(), a.getIndicadoresMalware(),
                a.getPontuacaoAnomalia(), a.getAlertasAvisos(), a.getTipoAtaque(), a.getAssinaturaAtaque(),
                a.getAcaoTomada(), a.getNivelSeveridade(), a.getInformacoesUsuario(), a.getInformacoesDispositivo(),
                a.getSegmentoRede(), a.getGeolocalizacao(), a.getInformacoesProxy(), a.getLogsFirewall(),
                a.getAlertasIdsIps(), a.getOrigemLog(), a.getExcluidoEm());
    }
}
