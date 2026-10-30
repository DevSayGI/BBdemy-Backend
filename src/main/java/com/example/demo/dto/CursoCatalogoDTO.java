package com.example.demo.dto;

public class CursoCatalogoDTO {

    public String id;
    public String titulo;
    public String resumo;
    public String autorId;
    public String categoria;
    public double avaliacaoMedia;

    public CursoCatalogoDTO(String id, String titulo, String resumo, String autorId, String categoria, double avaliacaoMedia) {
        this.id = id;
        this.titulo = titulo;
        this.resumo = resumo;
        this.autorId = autorId;
        this.categoria = categoria;
        this.avaliacaoMedia = avaliacaoMedia;
    }
}
