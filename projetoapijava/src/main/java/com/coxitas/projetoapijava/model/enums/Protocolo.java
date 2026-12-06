package com.coxitas.projetoapijava.model.enums;

/** Coluna "Protocol". */
public enum Protocolo implements ValorCsv {

    TCP("TCP"),
    UDP("UDP"),
    ICMP("ICMP");

    private final String valorCsv;

    Protocolo(String valorCsv) {
        this.valorCsv = valorCsv;
    }

    @Override
    public String getValorCsv() {
        return valorCsv;
    }

    @Override
    public String toString() {
        return valorCsv;
    }
}
