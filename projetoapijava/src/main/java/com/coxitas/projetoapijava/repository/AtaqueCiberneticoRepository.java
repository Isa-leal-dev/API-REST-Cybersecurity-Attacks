package com.coxitas.projetoapijava.repository;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.NivelSeveridade;
import com.coxitas.projetoapijava.model.enums.TipoAtaque;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Set;

public interface AtaqueCiberneticoRepository extends JpaRepository<AtaqueCibernetico, Long> {

    long countByTipoAtaque(TipoAtaque tipoAtaque);

    long countByNivelSeveridade(NivelSeveridade nivelSeveridade);

    boolean existsByHashRegistro(String hashRegistro);

    /** Dentre os hashes informados, retorna os que já existem no banco (usado para evitar duplicidade). */
    @Query("select a.hashRegistro from AtaqueCibernetico a where a.hashRegistro in :hashes")
    Set<String> findHashesExistentes(@Param("hashes") Collection<String> hashes);
}
