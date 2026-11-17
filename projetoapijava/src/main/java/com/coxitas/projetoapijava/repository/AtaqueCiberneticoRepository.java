package com.coxitas.projetoapijava.repository;

import com.coxitas.projetoapijava.model.AtaqueCibernetico;
import com.coxitas.projetoapijava.model.enums.NivelSeveridade;
import com.coxitas.projetoapijava.model.enums.TipoAtaque;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AtaqueCiberneticoRepository extends JpaRepository<AtaqueCibernetico, Long> {

    long countByTipoAtaque(TipoAtaque tipoAtaque);

    long countByNivelSeveridade(NivelSeveridade nivelSeveridade);
}
