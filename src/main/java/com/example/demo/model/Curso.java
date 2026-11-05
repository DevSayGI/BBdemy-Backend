package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.util.ArrayList;
import java.util.List;

public class Curso extends PanacheMongoEntity {
    public String titulo;
    public String descricao;
    public String autorId;
    public List<Aula> aulas = new ArrayList<>();
    public String categoria;
    public Double avaliacaoMedia;
    public Status status = Status.DRAFT;

    public enum Status {
        DRAFT,
        PUBLISHED,
        ARCHIVED
    }
}
