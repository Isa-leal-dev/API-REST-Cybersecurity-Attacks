package com.coxitas.projetoapijava.model.enums;

/** Coluna "Severity Level". */
public enum NivelSeveridade implements ValorCsv {

    BAIXO("Low"),
    MEDIO("Medium"),
    ALTO("High");

    private final String valorCsv;

    NivelSeveridade(String valorCsv) {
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
