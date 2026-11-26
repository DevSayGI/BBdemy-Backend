package com.example.demo.dto;

import java.util.List;

public class CursoCatalogoDTO {

    public String id;
    public String titulo;
    public String descricao;
    public String resumo;
    public String autorId;
    public List<String> aulas;
    public String categoria;
    public Double avaliacaoMedia;
    public String status;
    public List<CursoSemelhanteResponse> cursosSemelhantes = List.of();

    public CursoCatalogoDTO(
            String id,
            String titulo,
            String descricao,
            String resumo,
            String autorId,
            List<String> aulas,
            String categoria,
            Double avaliacaoMedia,
            String status) {
        this.id = id;
        this.titulo = titulo;
        this.descricao = descricao;
        this.resumo = resumo;
        this.autorId = autorId;
        this.aulas = aulas;
        this.categoria = categoria;
        this.avaliacaoMedia = avaliacaoMedia;
        this.status = status;
    }
}
