package com.example.demo.dto;

import com.example.demo.model.Conteudo;
import java.time.Instant;
import java.util.List;

public record ConteudoResponse(
        String id,
        String titulo,
        Conteudo.Tipo tipo,
        int ordem,
        String urlMaterial,
        int duracaoSegundos,
        String resumo,
        List<Float> embedding,
        Instant dataCriacao) {

    public static ConteudoResponse from(Conteudo conteudo) {
        return new ConteudoResponse(
                conteudo.id.toString(),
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
