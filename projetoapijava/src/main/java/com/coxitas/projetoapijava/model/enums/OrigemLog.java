package com.coxitas.projetoapijava.model.enums;

/** Coluna "Log Source". */
public enum OrigemLog implements ValorCsv {

    SERVIDOR("Server"),
    FIREWALL("Firewall");

    private final String valorCsv;

    OrigemLog(String valorCsv) {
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
