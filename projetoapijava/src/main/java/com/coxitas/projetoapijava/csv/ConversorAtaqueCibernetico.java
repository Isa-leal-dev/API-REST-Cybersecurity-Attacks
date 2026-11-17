package com.coxitas.projetoapijava.csv;

import com.coxitas.projetoapijava.exception.ConversaoException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.AcaoTomada;
import com.coxitas.projetoapijava.model.enums.NivelSeveridade;
import com.coxitas.projetoapijava.model.enums.OrigemLog;
import com.coxitas.projetoapijava.model.enums.Protocolo;
import com.coxitas.projetoapijava.model.enums.TipoAtaque;
import com.coxitas.projetoapijava.model.enums.TipoPacote;
import com.coxitas.projetoapijava.model.enums.TipoTrafego;
import com.coxitas.projetoapijava.model.enums.ValorCsv;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

import static com.coxitas.projetoapijava.csv.ColunaCsv.*;

/** Converte um {@link CSVRecord} em um objeto {@link AtaqueCibernetico}. */
@Component
public class ConversorAtaqueCibernetico {

    public static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * @throws ConversaoException se algum campo não puder ser convertido para o tipo esperado
     */
    public AtaqueCibernetico converter(CSVRecord r) {
        long n = r.getRecordNumber();
        return new AtaqueCibernetico(
                converterCampo(r, TIMESTAMP, v -> LocalDateTime.parse(v, FORMATO_DATA)),
                texto(r, SOURCE_IP_ADDRESS),
                texto(r, DESTINATION_IP_ADDRESS),
                converterCampo(r, SOURCE_PORT, Integer::valueOf),
                converterCampo(r, DESTINATION_PORT, Integer::valueOf),
                enumerado(r, PROTOCOL, Protocolo.class),
                converterCampo(r, PACKET_LENGTH, Integer::valueOf),
                enumerado(r, PACKET_TYPE, TipoPacote.class),
                enumerado(r, TRAFFIC_TYPE, TipoTrafego.class),
                texto(r, PAYLOAD_DATA),
                texto(r, MALWARE_INDICATORS),
                converterCampo(r, ANOMALY_SCORES, Double::valueOf),
                texto(r, ALERTS_WARNINGS),
                enumerado(r, ATTACK_TYPE, TipoAtaque.class),
                texto(r, ATTACK_SIGNATURE),
                enumerado(r, ACTION_TAKEN, AcaoTomada.class),
                enumerado(r, SEVERITY_LEVEL, NivelSeveridade.class),
                texto(r, USER_INFORMATION),
                texto(r, DEVICE_INFORMATION),
                texto(r, NETWORK_SEGMENT),
                texto(r, GEO_LOCATION_DATA),
                texto(r, PROXY_INFORMATION),
                texto(r, FIREWALL_LOGS),
                texto(r, IDS_IPS_ALERTS),
                enumerado(r, LOG_SOURCE, OrigemLog.class)
        );
    }

    /** Texto da coluna; campos vazios viram {@code null}. */
    private String texto(CSVRecord r, ColunaCsv coluna) {
        String valor = r.isMapped(coluna.getCabecalho()) ? r.get(coluna.getCabecalho()) : null;
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }

    /** Aplica a conversão; vazio vira {@code null} (a obrigatoriedade é checada pelo validador). */
    private <T> T converterCampo(CSVRecord r, ColunaCsv coluna, Function<String, T> conversao) {
        String valor = texto(r, coluna);
        if (valor == null) {
            return null;
        }
        try {
            return conversao.apply(valor);
        } catch (RuntimeException e) {
            throw new ConversaoException(r.getRecordNumber(), coluna.getCabecalho(), valor, e);
        }
    }

    private <E extends Enum<E> & ValorCsv> E enumerado(CSVRecord r, ColunaCsv coluna, Class<E> tipo) {
        return converterCampo(r, coluna, v -> ValorCsv.deValorCsv(tipo, v));
    }
}
