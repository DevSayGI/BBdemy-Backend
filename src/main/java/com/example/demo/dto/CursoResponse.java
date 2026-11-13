package com.example.demo.dto;

import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;

public record CursoResponse(
        String id,
        String titulo,
        String descricao,
        String autorId,
        String categoria,
        Double avaliacaoMedia,
        String status) {

    public static CursoResponse from(Curso curso) {
        return new CursoResponse(
                curso.id == null ? null : curso.id.toString(),
                curso.titulo,
                curso.descricao,
                curso.autorId,
                curso.categoria,
                curso.avaliacaoMedia,
                statusParaCuradoria(curso.status));
    }

    private static String statusParaCuradoria(StatusCurso status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case PENDENTE -> "EM_REVISAO";
            case APROVADO -> "PUBLICADO";
            case REJEITADO -> "REJEITADO";
        };
    }
}
