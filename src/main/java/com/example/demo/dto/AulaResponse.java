package com.example.demo.dto;

import com.example.demo.model.Aula;
import java.time.Instant;
import java.util.List;

public record AulaResponse(
        String id,
        String titulo,
        int ordem,
        Instant dataCriacao,
        List<ConteudoResponse> conteudos) {

    public static AulaResponse from(Aula aula) {
        return new AulaResponse(
                aula.id.toString(),
                aula.titulo,
                aula.ordem,
                aula.dataCriacao,
                aula.conteudos == null
                        ? List.of()
                        : aula.conteudos.stream()
                                .filter(conteudo -> conteudo != null)
                                .map(ConteudoResponse::from)
                                .toList());
    }
}
