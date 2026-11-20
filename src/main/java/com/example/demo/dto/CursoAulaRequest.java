package com.example.demo.dto;

public record CursoAulaRequest(
        String id,
        String titulo,
        String tipo,
        String videoUrl,
        Integer duracaoMin) {
}
