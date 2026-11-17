package com.coxitas.projetoapijava.model.enums;

/** Coluna "Action Taken". */
public enum AcaoTomada implements ValorCsv {

    REGISTRADO("Logged"),
    BLOQUEADO("Blocked"),
    IGNORADO("Ignored");

    private final String valorCsv;

    AcaoTomada(String valorCsv) {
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
