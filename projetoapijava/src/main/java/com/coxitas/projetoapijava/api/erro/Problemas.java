package com.coxitas.projetoapijava.api.erro;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

import java.time.OffsetDateTime;
import java.util.Locale;

/** Monta respostas de erro no formato RFC 9457 (application/problem+json). */
public final class Problemas {

    private Problemas() {
    }

    public static ProblemDetail criar(Mensagens mensagens, Locale locale, HttpStatusCode status,
                                      String codigo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(mensagens.get(locale, "erro.titulo." + status.value()));
        problema.setProperty("codigo", codigo);
        problema.setProperty("timestamp", OffsetDateTime.now().toString());
        return problema;
    }
}
