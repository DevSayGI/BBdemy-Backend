package com.example.demo.dto;

import java.util.List;

public record AulaRequest(
        String titulo,
        Integer ordem,
        List<ConteudoRequest> conteudos) {
}
