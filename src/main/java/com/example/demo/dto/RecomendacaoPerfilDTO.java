package com.example.demo.dto;

import java.util.List;

public record RecomendacaoPerfilDTO(

        String usuarioId,

        String area,

        List<String> interesses,

        List<String> categorias,

        List<String> cursosConcluidos,

        List<String> cursosEmAndamento

) {}