package com.coxitas.projetoapijava.validacao;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** Regras de negócio para um {@link AtaqueCibernetico} vindo do CSV. */
@Component
public class AtaqueCiberneticoValidador extends ValidadorAbstrato<AtaqueCibernetico> {

    static final int PORTA_MIN = 0;
    static final int PORTA_MAX = 65_535;
    static final int PACOTE_MIN = 1;
    static final int PACOTE_MAX = 65_535;
    static final double ANOMALIA_MIN = 0.0;
    static final double ANOMALIA_MAX = 100.0;

    @Override
    protected void verificar(AtaqueCibernetico a, List<String> erros) {
        if (obrigatorio(a.getDataHora(), "Timestamp", erros) && a.getDataHora().isAfter(LocalDateTime.now())) {
            erros.add("Timestamp não pode estar no futuro (valor: " + a.getDataHora() + ")");
        }

        if (obrigatorio(a.getIpOrigem(), "Source IP Address", erros)) {
            ipv4(a.getIpOrigem(), "Source IP Address", erros);
        }
        if (obrigatorio(a.getIpDestino(), "Destination IP Address", erros)) {
            ipv4(a.getIpDestino(), "Destination IP Address", erros);
        }
        ipv4(a.getInformacoesProxy(), "Proxy Information", erros); // opcional

        if (obrigatorio(a.getPortaOrigem(), "Source Port", erros)) {
            intervalo(a.getPortaOrigem(), PORTA_MIN, PORTA_MAX, "Source Port", erros);
        }
        if (obrigatorio(a.getPortaDestino(), "Destination Port", erros)) {
            intervalo(a.getPortaDestino(), PORTA_MIN, PORTA_MAX, "Destination Port", erros);
        }
        if (obrigatorio(a.getTamanhoPacote(), "Packet Length", erros)) {
            intervalo(a.getTamanhoPacote(), PACOTE_MIN, PACOTE_MAX, "Packet Length", erros);
        }
        if (obrigatorio(a.getPontuacaoAnomalia(), "Anomaly Scores", erros)) {
            intervalo(a.getPontuacaoAnomalia(), ANOMALIA_MIN, ANOMALIA_MAX, "Anomaly Scores", erros);
        }

        obrigatorio(a.getProtocolo(), "Protocol", erros);
        obrigatorio(a.getTipoPacote(), "Packet Type", erros);
        obrigatorio(a.getTipoTrafego(), "Traffic Type", erros);
        obrigatorio(a.getTipoAtaque(), "Attack Type", erros);
        obrigatorio(a.getAcaoTomada(), "Action Taken", erros);
        obrigatorio(a.getNivelSeveridade(), "Severity Level", erros);
        obrigatorio(a.getOrigemLog(), "Log Source", erros);
    }
}
