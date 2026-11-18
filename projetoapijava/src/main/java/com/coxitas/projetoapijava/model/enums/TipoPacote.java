package com.coxitas.projetoapijava.model.enums;

/** Coluna "Packet Type". */
public enum TipoPacote implements ValorCsv {

    DADOS("Data"),
    CONTROLE("Control");

    private final String valorCsv;

    TipoPacote(String valorCsv) {
        this.valorCsv = valorCsv;
    }

    @Override
    public String getValorCsv() {
        return valorCsv;
    }
}
