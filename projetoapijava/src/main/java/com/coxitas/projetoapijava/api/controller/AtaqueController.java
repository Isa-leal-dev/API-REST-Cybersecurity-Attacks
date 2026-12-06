package com.coxitas.projetoapijava.api.controller;

import com.coxitas.projetoapijava.api.AtaqueService;
import com.coxitas.projetoapijava.api.dto.AtaqueRequest;
import com.coxitas.projetoapijava.api.dto.AtaqueResponse;
import com.coxitas.projetoapijava.api.dto.FiltroAtaque;
import com.coxitas.projetoapijava.api.dto.Pagina;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * CRUD de ataques cibernéticos (etapas 02-05).
 * <pre>
 * GET    /api/ataques                 lista paginada com filtros combinados
 * GET    /api/ataques/{id}            um registro
 * POST   /api/ataques                 cria (ADMIN)                    → 201 + Location
 * PUT    /api/ataques/{id}            atualiza (ADMIN)
 * DELETE /api/ataques/{id}            exclusão lógica (ADMIN)          → 204
 * POST   /api/ataques/{id}/restaurar  desfaz a exclusão lógica (ADMIN)
 * </pre>
 */
@RestController
@RequestMapping("/api/ataques")
@Tag(name = "Ataques", description = "Consulta, filtros e gerenciamento dos ataques cibernéticos")
public class AtaqueController {

    private final AtaqueService service;

    public AtaqueController(AtaqueService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista ataques com filtros combinados e paginação",
            description = "Ex.: ?tipoAtaque=DDOS&nivelSeveridade=ALTO&dataInicio=2023-01-01T00:00:00&page=0&size=20&sort=pontuacaoAnomalia,desc")
    public Pagina<AtaqueResponse> listar(@ParameterObject FiltroAtaque filtro,
                                         @ParameterObject @PageableDefault(size = 20, sort = "dataHora",
                                                 direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listar(filtro, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um ataque pelo id")
    @ApiResponse(responseCode = "404", description = "Não encontrado ou excluído")
    public AtaqueResponse buscar(@Parameter(example = "1") @PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @Operation(summary = "Cria um ataque (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Criado")
    @ApiResponse(responseCode = "409", description = "Já existe um registro com os mesmos dados")
    public ResponseEntity<AtaqueResponse> criar(@Valid @RequestBody AtaqueRequest request) {
        AtaqueResponse criado = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza todos os campos de um ataque (ADMIN)")
    public AtaqueResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtaqueRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclusão lógica (ADMIN): o registro deixa de aparecer, mas continua no banco")
    @ApiResponse(responseCode = "204", description = "Excluído")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restaurar")
    @Operation(summary = "Restaura um ataque excluído logicamente (ADMIN)")
    public AtaqueResponse restaurar(@PathVariable Long id) {
        return service.restaurar(id);
    }
}
