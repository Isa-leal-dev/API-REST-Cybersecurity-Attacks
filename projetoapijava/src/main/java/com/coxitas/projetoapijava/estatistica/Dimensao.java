package com.coxitas.projetoapijava.estatistica;

/** Campos pelos quais as estatísticas podem ser agrupadas ({@code ?agruparPor=}). */
public enum Dimensao {
    TIPO_ATAQUE("tipoAtaque"),
    NIVEL_SEVERIDADE("nivelSeveridade"),
    PROTOCOLO("protocolo"),
    ACAO_TOMADA("acaoTomada"),
    TIPO_TRAFEGO("tipoTrafego"),
    ORIGEM_LOG("origemLog"),
    SEGMENTO_REDE("segmentoRede");

    private final String atributo;

    Dimensao(String atributo) {
        this.atributo = atributo;
    }

    /** Nome do atributo na entidade. */
    public String getAtributo() {
        return atributo;
    }
}
