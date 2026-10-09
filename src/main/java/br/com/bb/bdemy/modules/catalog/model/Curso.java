package br.com.bb.bbdemy.modules.catalog.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.util.List;

public class Curso extends PanacheMongoEntity {

    public String titulo;
    public String descricao;
    public String autorId;
    public List<String> aulas;
    public String categoria;
    public Double avaliacaoMedia;
    public Status status = Status.DRAFT;

    public enum Status {
        DRAFT,
        PUBLISHED,
        ARCHIVED
    }
}
