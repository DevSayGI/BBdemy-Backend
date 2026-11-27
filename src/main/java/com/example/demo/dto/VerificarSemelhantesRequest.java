package com.example.demo.dto;

public record VerificarSemelhantesRequest(
        String cursoId,
        String titulo,
        String descricao,
        String categoria) {
}
