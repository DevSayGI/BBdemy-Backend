package com.example.demo.model;

public enum StatusCurso {
    RASCUNHO,
    EM_REVISAO,
    PUBLICADO,
    REJEITADO,
    DRAFT,
    PENDENTE,
    PUBLISHED,
    APROVADO,
    ARCHIVED;

    public StatusCurso canonico() {
        return switch (this) {
            case PENDENTE -> EM_REVISAO;
            case PUBLISHED, APROVADO -> PUBLICADO;
            case ARCHIVED, DRAFT -> RASCUNHO;
            default -> this;
        };
    }

    public static StatusCurso deApi(String valor) {
        if (valor == null || valor.isBlank()) {
            return RASCUNHO;
        }
        try {
            return valueOf(valor.trim().toUpperCase()).canonico();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("status deve ser RASCUNHO, EM_REVISAO, PUBLICADO ou REJEITADO.");
        }
    }
}
