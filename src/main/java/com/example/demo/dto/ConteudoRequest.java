package com.example.demo.dto;

import com.example.demo.model.Conteudo;
import java.util.List;

public record ConteudoRequest(
        String titulo,
        Conteudo.Tipo tipo,
        Integer ordem,
        String urlMaterial,
        Integer duracaoSegundos,
        String resumo,
        List<Float> embedding) {
}
