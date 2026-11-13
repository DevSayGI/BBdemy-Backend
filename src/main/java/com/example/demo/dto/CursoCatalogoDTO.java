package com.example.demo.dto;

import com.example.demo.model.StatusCurso;

public class CursoCatalogoDTO {

    public String id;
    public String titulo;
    public String resumo;
    public String autorId;
    public String categoria;
    public Double avaliacaoMedia;
    public StatusCurso status;

    public CursoCatalogoDTO(
            String id,
            String titulo,
            String resumo,
            String autorId,
            String categoria,
            Double avaliacaoMedia,
            StatusCurso status) {
        this.id = id;
        this.titulo = titulo;
        this.resumo = resumo;
        this.autorId = autorId;
        this.categoria = categoria;
        this.avaliacaoMedia = avaliacaoMedia;
        this.status = status;
    }
}
