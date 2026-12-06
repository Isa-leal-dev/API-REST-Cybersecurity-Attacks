package com.coxitas.projetoapijava.estatistica;

import com.coxitas.projetoapijava.api.AtaqueSpecifications;
import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.AcaoTomada;
import com.coxitas.projetoapijava.model.enums.NivelSeveridade;
import com.coxitas.projetoapijava.model.enums.TipoAtaque;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.LocalDateTimeField;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Estatísticas calculadas no banco com GROUP BY (Criteria API → SQL), respeitando os mesmos filtros
 * combinados da listagem. Exemplo do SQL gerado para {@link #porTipoAtaque}:
 * <pre>
 * SELECT tipo_ataque, COUNT(*), AVG(pontuacao_anomalia), MAX(pontuacao_anomalia),
 *        SUM(CASE WHEN nivel_severidade = 'BAIXO' THEN 1 ELSE 0 END), ...
 * FROM ataque_cibernetico WHERE excluido_em IS NULL [AND filtros...]
 * GROUP BY tipo_ataque ORDER BY tipo_ataque
 * </pre>
 */
@Service
@Transactional(readOnly = true)
public class EstatisticaService {

    private final EntityManager em;

    public EstatisticaService(EntityManager em) {
        this.em = em;
    }

    public List<EstatisticaTipoAtaque> porTipoAtaque(FiltroAtaque filtro) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> q = cb.createTupleQuery();
        Root<AtaqueCibernetico> r = q.from(AtaqueCibernetico.class);
        Path<TipoAtaque> tipo = r.get("tipoAtaque");
        Path<Double> pontuacao = r.get("pontuacaoAnomalia");

        q.multiselect(tipo, cb.count(r), cb.avg(pontuacao), cb.max(pontuacao),
                        contarSe(cb, r.get("nivelSeveridade"), NivelSeveridade.BAIXO),
                        contarSe(cb, r.get("nivelSeveridade"), NivelSeveridade.MEDIO),
                        contarSe(cb, r.get("nivelSeveridade"), NivelSeveridade.ALTO),
                        contarSe(cb, r.get("acaoTomada"), AcaoTomada.BLOQUEADO))
                .groupBy(tipo)
                .orderBy(cb.asc(tipo));
        aplicarFiltro(q, r, cb, filtro);

        List<Tuple> linhas = em.createQuery(q).getResultList();
        long totalGeral = linhas.stream().mapToLong(t -> t.get(1, Long.class)).sum();
        return linhas.stream().map(t -> new EstatisticaTipoAtaque(
                t.get(0, TipoAtaque.class),
                t.get(1, Long.class),
                percentual(t.get(1, Long.class), totalGeral),
                arredondar(t.get(2, Double.class)),
                t.get(3, Double.class),
                numero(t.get(4)), numero(t.get(5)), numero(t.get(6)), numero(t.get(7)))).toList();
    }

    public List<ContagemGrupo> agrupar(Dimensao dimensao, FiltroAtaque filtro) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> q = cb.createTupleQuery();
        Root<AtaqueCibernetico> r = q.from(AtaqueCibernetico.class);
        Path<Object> campo = r.get(dimensao.getAtributo());
        Expression<Long> total = cb.count(r);

        q.multiselect(campo, total, cb.avg(r.get("pontuacaoAnomalia")))
                .groupBy(campo)
                .orderBy(cb.desc(total));
        aplicarFiltro(q, r, cb, filtro);

        List<Tuple> linhas = em.createQuery(q).getResultList();
        long totalGeral = linhas.stream().mapToLong(t -> t.get(1, Long.class)).sum();
        return linhas.stream().map(t -> new ContagemGrupo(
                Objects.toString(t.get(0), null),
                t.get(1, Long.class),
                percentual(t.get(1, Long.class), totalGeral),
                arredondar(t.get(2, Double.class)))).toList();
    }

    /**
     * Série mensal: {@code GROUP BY EXTRACT(YEAR ...), EXTRACT(MONTH ...)}, em ordem cronológica.
     * Meses sem ataques não aparecem.
     */
    public List<ContagemMensal> porMes(FiltroAtaque filtro) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> q = cb.createTupleQuery();
        Root<AtaqueCibernetico> r = q.from(AtaqueCibernetico.class);
        Path<LocalDateTime> data = r.get("dataHora");
        Expression<Integer> ano = cb.extract(LocalDateTimeField.YEAR, data);
        Expression<Integer> mes = cb.extract(LocalDateTimeField.MONTH, data);

        q.multiselect(ano, mes, cb.count(r), contarSe(cb, r.get("nivelSeveridade"), NivelSeveridade.ALTO), cb.greatest(data))
                .groupBy(ano, mes)
                .orderBy(cb.asc(ano), cb.asc(mes));
        aplicarFiltro(q, r, cb, filtro);

        return em.createQuery(q).getResultList().stream().map(t -> new ContagemMensal(
                "%04d-%02d".formatted(numero(t.get(0)), numero(t.get(1))),
                t.get(2, Long.class),
                numero(t.get(3)),
                t.get(4, LocalDateTime.class))).toList();
    }

    public long contar(FiltroAtaque filtro) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Long> q = cb.createQuery(Long.class);
        Root<AtaqueCibernetico> r = q.from(AtaqueCibernetico.class);
        q.select(cb.count(r));
        aplicarFiltro(q, r, cb, filtro);
        return em.createQuery(q).getSingleResult();
    }

    private static void aplicarFiltro(CriteriaQuery<?> q, Root<AtaqueCibernetico> r, CriteriaBuilder cb, FiltroAtaque filtro) {
        Specification<AtaqueCibernetico> spec = AtaqueSpecifications.de(filtro == null ? FiltroAtaque.vazio() : filtro);
        Predicate predicado = spec.toPredicate(r, q, cb);
        if (predicado != null) {
            q.where(predicado);
        }
    }

    private static <T> Expression<Long> contarSe(CriteriaBuilder cb, Path<T> campo, T valor) {
        return cb.sum(cb.<Long>selectCase().when(cb.equal(campo, valor), 1L).otherwise(0L));
    }

    private static long numero(Object valor) {
        return valor == null ? 0 : ((Number) valor).longValue();
    }

    private static double percentual(long parte, long total) {
        return total == 0 ? 0 : Math.round(parte * 10_000.0 / total) / 100.0;
    }

    private static Double arredondar(Double valor) {
        return valor == null ? null : Math.round(valor * 100.0) / 100.0;
    }
}
