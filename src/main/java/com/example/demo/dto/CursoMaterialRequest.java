package com.example.demo.dto;

public record CursoMaterialRequest(
        String id,
        String nome,
        String tipo,
        String url,
        String aulaId) {
}
