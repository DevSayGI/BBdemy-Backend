package com.example.demo.dto;

import java.util.List;
import java.time.Instant;

public record CursoPendenteResponse(
        String id,
        String titulo,
        String instrutor,
        String matriculaInstrutor,
        String unidade,
        Instant dataSubmissao,
        Instant dataDecisao,
        String decisaoPor,
        String motivoRejeicao,
        List<CursoSemelhanteResponse> cursosSemelhantes) {

    public CursoPendenteResponse(
            String id,
            String titulo,
            String instrutor,
            String matriculaInstrutor,
            String unidade,
            Instant dataSubmissao,
            Instant dataDecisao,
            String decisaoPor,
            String motivoRejeicao) {
        this(
                id,
                titulo,
                instrutor,
                matriculaInstrutor,
                unidade,
                dataSubmissao,
                dataDecisao,
                decisaoPor,
                motivoRejeicao,
                List.of());
    }

    public CursoPendenteResponse {
        cursosSemelhantes = cursosSemelhantes == null ? List.of() : List.copyOf(cursosSemelhantes);
    }
}
