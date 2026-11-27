package com.example.demo.dto;

import java.util.List;

public record CursoAulaRequest(
        String id,
        String titulo,
        String tipo,
        String videoUrl,
        Integer duracaoMin,
        List<ConteudoRequest> conteudos) {
}
