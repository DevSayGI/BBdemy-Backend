package com.example.demo.dto;

public record CursoCreateRequest(
        String titulo,
        String descricao,
        String autorId,
        String categoria) {
}
