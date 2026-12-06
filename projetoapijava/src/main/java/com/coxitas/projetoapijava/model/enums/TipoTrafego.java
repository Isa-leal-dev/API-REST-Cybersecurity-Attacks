package com.coxitas.projetoapijava.model.enums;

/** Coluna "Traffic Type". */
public enum TipoTrafego implements ValorCsv {

    DNS("DNS"),
    HTTP("HTTP"),
    FTP("FTP");

    private final String valorCsv;

    TipoTrafego(String valorCsv) {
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
