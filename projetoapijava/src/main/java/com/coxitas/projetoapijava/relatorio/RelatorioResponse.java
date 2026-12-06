package com.coxitas.projetoapijava.relatorio;

import java.time.LocalDateTime;
import java.util.UUID;

/** Situação de um relatório. {@code download} só é preenchido quando o status é CONCLUIDO. */
public record RelatorioResponse(UUID id, TipoRelatorio tipo, StatusRelatorio status, String solicitante,
                                LocalDateTime criadoEm, LocalDateTime iniciadoEm, LocalDateTime concluidoEm,
                                long registros, String mensagemErro, String download) {

    public static RelatorioResponse de(Relatorio r) {
        String download = r.getStatus() == StatusRelatorio.CONCLUIDO ? "/api/relatorios/" + r.getId() + "/arquivo" : null;
        return new RelatorioResponse(r.getId(), r.getTipo(), r.getStatus(), r.getSolicitante(), r.getCriadoEm(),
                r.getIniciadoEm(), r.getConcluidoEm(), r.getRegistros(), r.getMensagemErro(), download);
    }
}
