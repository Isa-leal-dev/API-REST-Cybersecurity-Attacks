package com.coxitas.projetoapijava.api;

import com.coxitas.projetoapijava.api.dto.AtaqueRequest;
import com.coxitas.projetoapijava.api.dto.AtaqueResponse;
import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import com.coxitas.projetoapijava.api.dto.Pagina;
import com.coxitas.projetoapijava.api.erro.ConflitoException;
import com.coxitas.projetoapijava.api.erro.RecursoNaoEncontradoException;
import com.coxitas.projetoapijava.api.erro.RequisicaoInvalidaException;
import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.repository.AtaqueCiberneticoRepository;
import com.coxitas.projetoapijava.validacao.Validador;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.TreeSet;

/** Regras do CRUD de ataques cibernéticos (com exclusão lógica). */
@Service
public class AtaqueService {

    /** Campos aceitos em {@code ?sort=}: evita erro 500 com nomes inexistentes. */
    public static final Set<String> CAMPOS_ORDENAVEIS = new TreeSet<>(Set.of(
            "id", "dataHora", "ipOrigem", "ipDestino", "portaOrigem", "portaDestino", "protocolo",
            "tamanhoPacote", "tipoPacote", "tipoTrafego", "pontuacaoAnomalia", "tipoAtaque", "acaoTomada",
            "nivelSeveridade", "segmentoRede", "geolocalizacao", "origemLog", "excluidoEm"));

    private final AtaqueCiberneticoRepository repository;
    private final Validador<AtaqueCibernetico> validador;

    public AtaqueService(AtaqueCiberneticoRepository repository, Validador<AtaqueCibernetico> validador) {
        this.repository = repository;
        this.validador = validador;
    }

    @Transactional(readOnly = true)
    public Pagina<AtaqueResponse> listar(FiltroAtaque filtro, Pageable pageable) {
        validarOrdenacao(pageable.getSort());
        return Pagina.de(repository.findAll(AtaqueSpecifications.de(filtro), pageable), AtaqueResponse::de);
    }

    @Transactional(readOnly = true)
    public AtaqueResponse buscar(Long id) {
        return AtaqueResponse.de(buscarAtivo(id));
    }

    @Transactional
    public AtaqueResponse criar(AtaqueRequest request) {
        AtaqueCibernetico novo = request.paraEntidade();
        validador.validarOuLancar(novo, 0);
        repository.findByHashRegistro(novo.calcularHash()).ifPresent(existente -> {
            throw new ConflitoException("ataque.duplicado", existente.getId());
        });
        return AtaqueResponse.de(repository.saveAndFlush(novo));
    }

    @Transactional
    public AtaqueResponse atualizar(Long id, AtaqueRequest request) {
        AtaqueCibernetico ataque = buscarAtivo(id);
        request.aplicarEm(ataque);
        validador.validarOuLancar(ataque, 0);
        return AtaqueResponse.de(repository.saveAndFlush(ataque));
    }

    /** Exclusão lógica: marca {@code excluidoEm}; o registro some das consultas, mas continua no banco. */
    @Transactional
    public void excluir(Long id) {
        buscarAtivo(id).excluir();
    }

    @Transactional
    public AtaqueResponse restaurar(Long id) {
        AtaqueCibernetico ataque = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("ataque.nao-encontrado", id));
        if (!ataque.isExcluido()) {
            throw new ConflitoException("ataque.nao-excluido", id);
        }
        ataque.restaurar();
        return AtaqueResponse.de(ataque);
    }

    private AtaqueCibernetico buscarAtivo(Long id) {
        return repository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("ataque.nao-encontrado", id));
    }

    private void validarOrdenacao(Sort sort) {
        for (Sort.Order ordem : sort) {
            if (!CAMPOS_ORDENAVEIS.contains(ordem.getProperty())) {
                throw new RequisicaoInvalidaException("paginacao.ordenacao.invalida", ordem.getProperty(),
                        String.join(", ", CAMPOS_ORDENAVEIS));
            }
        }
    }
}
