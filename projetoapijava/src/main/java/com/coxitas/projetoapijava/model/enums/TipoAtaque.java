package com.coxitas.projetoapijava.model.enums;

/** Coluna "Attack Type". */
public enum TipoAtaque implements ValorCsv {

    MALWARE("Malware"),
    DDOS("DDoS"),
    INTRUSAO("Intrusion");

    private final String valorCsv;

    TipoAtaque(String valorCsv) {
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
