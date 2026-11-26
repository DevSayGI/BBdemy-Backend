package com.example.demo.dto;

import java.util.List;

public record CursoSemelhanteResponse(
        String id,
        String titulo,
        String categoria,
        String status,
        String autorId,
        String instrutor,
        double similaridade,
        List<String> criteriosEmComum) {
}
