package com.coxitas.projetoapijava.api;

import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import com.coxitas.projetoapijava.api.erro.RequisicaoInvalidaException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Traduz um {@link FiltroAtaque} em uma {@link Specification} (cláusula WHERE dinâmica).
 * Cada filtro informado vira um predicado; todos são combinados com AND.
 */
public final class AtaqueSpecifications {

    private AtaqueSpecifications() {
    }

    public static Specification<AtaqueCibernetico> de(FiltroAtaque f) {
        validar(f);
        List<Specification<AtaqueCibernetico>> specs = new ArrayList<>();

        switch (f.situacaoOuPadrao()) {
            case ATIVOS -> specs.add((r, q, cb) -> cb.isNull(r.get("excluidoEm")));
            case EXCLUIDOS -> specs.add((r, q, cb) -> cb.isNotNull(r.get("excluidoEm")));
            case TODOS -> { }
        }
        emLista(specs, "tipoAtaque", f.tipoAtaque());
        emLista(specs, "nivelSeveridade", f.nivelSeveridade());
        emLista(specs, "protocolo", f.protocolo());
        emLista(specs, "acaoTomada", f.acaoTomada());
        emLista(specs, "tipoTrafego", f.tipoTrafego());
        emLista(specs, "origemLog", f.origemLog());

        if (temTexto(f.ipOrigem())) {
            String prefixo = f.ipOrigem().strip() + "%";
            specs.add((r, q, cb) -> cb.like(r.get("ipOrigem"), prefixo));
        }
        if (temTexto(f.ipDestino())) {
            String prefixo = f.ipDestino().strip() + "%";
            specs.add((r, q, cb) -> cb.like(r.get("ipDestino"), prefixo));
        }
        if (temTexto(f.segmentoRede())) {
            specs.add((r, q, cb) -> cb.equal(r.get("segmentoRede"), f.segmentoRede().strip()));
        }
        if (temTexto(f.texto())) {
            String termo = "%" + f.texto().strip().toLowerCase(Locale.ROOT) + "%";
            specs.add((r, q, cb) -> cb.or(
                    cb.like(cb.lower(r.get("informacoesUsuario")), termo),
                    cb.like(cb.lower(r.get("informacoesDispositivo")), termo),
                    cb.like(cb.lower(r.get("geolocalizacao")), termo),
                    cb.like(cb.lower(r.get("dadosPayload")), termo)));
        }
        if (f.dataInicio() != null) {
            specs.add((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("dataHora"), f.dataInicio()));
        }
        if (f.dataFim() != null) {
            specs.add((r, q, cb) -> cb.lessThanOrEqualTo(r.get("dataHora"), f.dataFim()));
        }
        if (f.pontuacaoMin() != null) {
            specs.add((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("pontuacaoAnomalia"), f.pontuacaoMin()));
        }
        if (f.pontuacaoMax() != null) {
            specs.add((r, q, cb) -> cb.lessThanOrEqualTo(r.get("pontuacaoAnomalia"), f.pontuacaoMax()));
        }
        return Specification.allOf(specs);
    }

    private static void validar(FiltroAtaque f) {
        if (f.dataInicio() != null && f.dataFim() != null && f.dataInicio().isAfter(f.dataFim())) {
            throw new RequisicaoInvalidaException("filtro.datas.invalidas");
        }
        if (f.pontuacaoMin() != null && f.pontuacaoMax() != null && f.pontuacaoMin() > f.pontuacaoMax()) {
            throw new RequisicaoInvalidaException("filtro.pontuacao.invalida");
        }
    }

    private static void emLista(List<Specification<AtaqueCibernetico>> specs, String atributo, Collection<?> valores) {
        if (valores != null && !valores.isEmpty()) {
            specs.add((r, q, cb) -> r.get(atributo).in(valores));
        }
    }

    private static boolean temTexto(String s) {
        return s != null && !s.isBlank();
    }
}
