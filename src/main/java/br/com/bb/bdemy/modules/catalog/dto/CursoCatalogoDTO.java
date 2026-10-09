package br.com.bb.bbdemy.modules.catalog.dto;

public class CursoCatalogoDTO {

    public String id;
    public String titulo;
    public String resumo;
    public String autorId;
    public String categoria;

    public CursoCatalogoDTO(String id, String titulo, String resumo, String autorId, String categoria) {
        this.id = id;
        this.titulo = titulo;
        this.resumo = resumo;
        this.autorId = autorId;
        this.categoria = categoria;
    }
}
