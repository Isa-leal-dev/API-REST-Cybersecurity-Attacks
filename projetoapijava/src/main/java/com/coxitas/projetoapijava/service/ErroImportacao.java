package com.coxitas.projetoapijava.service;

/** Um registro do CSV que foi rejeitado e o motivo. */
public record ErroImportacao(long registro, String tipo, String mensagem) {
}
