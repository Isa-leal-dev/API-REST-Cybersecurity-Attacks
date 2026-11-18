package com.coxitas.projetoapijava.api.dto;

/** Filtro pela exclusão lógica. */
public enum Situacao {
    /** Somente registros não excluídos (padrão). */
    ATIVOS,
    /** Somente registros excluídos logicamente. */
    EXCLUIDOS,
    /** Todos. */
    TODOS
}
