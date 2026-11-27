package com.example.demo.dto;

import java.util.List;

public record SaldoPontosResponse(
        String usuarioId,
        String nome,
        Integer pontos,
        List<CursoResumo> cursosCriados) {

    public SaldoPontosResponse {
        cursosCriados = cursosCriados == null ? List.of() : List.copyOf(cursosCriados);
    }

    public record CursoResumo(
            String cursoId,
            String titulo,
            Long visualizacoes,
            Double avaliacaoMedia,
            Integer pontuacaoTotal) {
    }
}
