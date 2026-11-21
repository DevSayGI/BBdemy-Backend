package com.example.demo.dto;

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
        String motivoRejeicao) {
}
