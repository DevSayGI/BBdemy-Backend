package com.example.demo.dto;

import com.example.demo.model.Conteudo;
import java.time.Instant;

public record ConteudoResponse(
        String id,
        String cursoId,
        String titulo,
        Conteudo.Tipo tipo,
        int ordem,
        String urlMaterial,
        int duracaoSegundos,
        String resumo,
        float[] embedding,
        Instant dataCriacao) {

    public static ConteudoResponse from(Conteudo conteudo) {
        return new ConteudoResponse(
                conteudo.id.toString(),
                conteudo.cursoId.toString(),
                conteudo.titulo,
                conteudo.tipo,
                conteudo.ordem,
                conteudo.urlMaterial,
                conteudo.duracaoSegundos,
                conteudo.resumo,
                conteudo.embedding,
                conteudo.dataCriacao);
    }
}
