package com.example.demo.dto;

import java.util.List;

public record CursoCreateRequest(
        String titulo,
        String descricao,
        String autorId,
        String categoria,
        String status,
        List<CursoAulaRequest> aulas,
        List<CursoMaterialRequest> materiais) {
}
