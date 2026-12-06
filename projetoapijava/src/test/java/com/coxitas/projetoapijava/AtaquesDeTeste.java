package com.coxitas.projetoapijava;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.*;

import java.time.LocalDateTime;

/** Objetos prontos para os testes (baseados no 1º registro do CSV). */
public final class AtaquesDeTeste {

    private AtaquesDeTeste() {
    }

    public static AtaqueCibernetico ataqueValido() {
        return new AtaqueCibernetico(
                LocalDateTime.of(2023, 5, 30, 6, 33, 58), "103.216.15.12", "84.9.164.252",
                31225, 17616, Protocolo.ICMP, 503, TipoPacote.DADOS, TipoTrafego.HTTP,
                "payload", "IoC Detected", 28.67, null, TipoAtaque.MALWARE, "Known Pattern B",
                AcaoTomada.REGISTRADO, NivelSeveridade.BAIXO, "Reyansh Dugal", "Mozilla/5.0",
                "Segment A", "Jamshedpur, Sikkim", "150.9.97.135", "Log Data", null, OrigemLog.SERVIDOR);
    }
}
