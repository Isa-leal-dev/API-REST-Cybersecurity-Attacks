package com.coxitas.projetoapijava.csv;

import java.util.Arrays;

/** As 25 colunas do arquivo cybersecurity_attacks.csv, na ordem em que aparecem. */
public enum ColunaCsv {

    TIMESTAMP("Timestamp"),
    SOURCE_IP_ADDRESS("Source IP Address"),
    DESTINATION_IP_ADDRESS("Destination IP Address"),
    SOURCE_PORT("Source Port"),
    DESTINATION_PORT("Destination Port"),
    PROTOCOL("Protocol"),
    PACKET_LENGTH("Packet Length"),
    PACKET_TYPE("Packet Type"),
    TRAFFIC_TYPE("Traffic Type"),
    PAYLOAD_DATA("Payload Data"),
    MALWARE_INDICATORS("Malware Indicators"),
    ANOMALY_SCORES("Anomaly Scores"),
    ALERTS_WARNINGS("Alerts/Warnings"),
    ATTACK_TYPE("Attack Type"),
    ATTACK_SIGNATURE("Attack Signature"),
    ACTION_TAKEN("Action Taken"),
    SEVERITY_LEVEL("Severity Level"),
    USER_INFORMATION("User Information"),
    DEVICE_INFORMATION("Device Information"),
    NETWORK_SEGMENT("Network Segment"),
    GEO_LOCATION_DATA("Geo-location Data"),
    PROXY_INFORMATION("Proxy Information"),
    FIREWALL_LOGS("Firewall Logs"),
    IDS_IPS_ALERTS("IDS/IPS Alerts"),
    LOG_SOURCE("Log Source");

    private final String cabecalho;

    ColunaCsv(String cabecalho) {
        this.cabecalho = cabecalho;
    }

    /** Nome exato da coluna no cabeçalho do CSV. */
    public String getCabecalho() {
        return cabecalho;
    }

    public static String[] cabecalhos() {
        return Arrays.stream(values()).map(ColunaCsv::getCabecalho).toArray(String[]::new);
    }
}
