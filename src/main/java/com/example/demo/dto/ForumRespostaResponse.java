package com.example.demo.dto;

import com.example.demo.model.ForumResposta;
import com.example.demo.model.Perfil;
import java.time.Instant;

public record ForumRespostaResponse(
        String id,
        String autorId,
        String autorNome,
        Perfil autorPerfil,
        String texto,
        Instant em,
        boolean oficial) {

    public static ForumRespostaResponse from(ForumResposta resposta) {
        return new ForumRespostaResponse(
                resposta.id,
                resposta.autorId,
                resposta.autorNome,
                resposta.autorPerfil,
                resposta.texto,
                resposta.criadoEm,
                resposta.oficial);
    }
}
