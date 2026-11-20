package com.example.demo.dto;

import com.example.demo.model.StatusProgresso;
import java.time.Instant;
import java.util.List;

// ProgressoCurso do front (aprendizado.models.ts), mais o status da história 2.2.5.
public record ProgressoResponse(
        String cursoId,
        int percentual,
        List<String> aulasConcluidas,
        int totalAulas,
        int aulasRestantes,
        String moduloAtual,
        String proximaAulaId,
        String proximaAulaTitulo,
        String ultimaAulaId,
        Instant atualizadoEm,
        StatusProgresso status,
        Instant concluidoEm) {
}
