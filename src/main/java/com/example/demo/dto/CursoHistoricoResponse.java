package com.example.demo.dto;

// Item do histórico (BE-13), no formato CursoAprendizado do front (aprendizado.models.ts).
public record CursoHistoricoResponse(
        String id,
        String titulo,
        String categoria,
        ProgressoResponse progresso) {
}
