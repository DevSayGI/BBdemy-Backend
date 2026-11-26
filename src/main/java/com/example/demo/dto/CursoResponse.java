package com.example.demo.dto;

import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import java.util.List;

public record CursoResponse(
        String id,
        String titulo,
        String descricao,
        String autorId,
        String categoria,
        Double avaliacaoMedia,
        String status,
        List<CursoSemelhanteResponse> cursosSemelhantes) {

    public CursoResponse(
            String id,
            String titulo,
            String descricao,
            String autorId,
            String categoria,
            Double avaliacaoMedia,
            String status) {
        this(id, titulo, descricao, autorId, categoria, avaliacaoMedia, status, List.of());
    }

    public CursoResponse {
        cursosSemelhantes = cursosSemelhantes == null ? List.of() : List.copyOf(cursosSemelhantes);
    }

    public static CursoResponse from(Curso curso) {
        return from(curso, List.of());
    }

    public static CursoResponse from(Curso curso, List<CursoSemelhanteResponse> cursosSemelhantes) {
        return new CursoResponse(
                curso.id == null ? null : curso.id.toString(),
                curso.titulo,
                curso.descricao,
                curso.autorId,
                curso.categoria,
                curso.avaliacaoMedia,
                statusParaCuradoria(curso.status),
                cursosSemelhantes);
    }

    private static String statusParaCuradoria(StatusCurso status) {
        if (status == null) {
            return null;
        }
        return status.canonico().name();
    }
}
