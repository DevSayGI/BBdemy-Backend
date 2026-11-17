package com.example.demo.dto;

import com.example.demo.model.ForumTopico;
import com.example.demo.model.Perfil;
import java.time.Instant;
import java.util.List;

public record ForumTopicoResponse(
        String id,
        String cursoId,
        String titulo,
        String texto,
        String autorId,
        String autorNome,
        Perfil autorPerfil,
        Instant em,
        boolean resolvido,
        List<ForumRespostaResponse> respostas) {

    public static ForumTopicoResponse from(ForumTopico topico) {
        List<ForumRespostaResponse> respostas = topico.respostas == null
                ? List.of()
                : topico.respostas.stream()
                        .filter(resposta -> resposta != null)
                        .map(ForumRespostaResponse::from)
                        .toList();
        return new ForumTopicoResponse(
                topico.id == null ? null : topico.id.toString(),
                topico.cursoId,
                topico.titulo,
                topico.texto,
                topico.autorId,
                topico.autorNome,
                topico.autorPerfil,
                topico.criadoEm,
                topico.resolvido,
                respostas);
    }
}
