package com.example.demo.dto;

import java.time.Instant;

public record AvaliacaoResponse(
        String id,
        String cursoId,
        String usuarioId,
        Integer nota,
        String comentario,
        Integer pontosGerados,
        Instant criadoEm,
        Double avaliacaoMedia,
        Integer pontuacaoTotal) {
}
