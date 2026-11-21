package com.example.demo.dto;

import com.example.demo.model.Inscricao;
import java.time.Instant;

public record InscricaoResponse(
        String id,
        String usuarioId,
        String cursoId,
        Instant criadoEm) {

    public static InscricaoResponse from(Inscricao inscricao) {
        return new InscricaoResponse(
                inscricao.id == null ? null : inscricao.id.toString(),
                inscricao.usuarioId,
                inscricao.cursoId,
                inscricao.criadoEm);
    }
}
