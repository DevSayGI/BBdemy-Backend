package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Curso extends PanacheMongoEntity {
    public String titulo;
    public String descricao;
    public String autorId;
    public CursoStatus status;
    public LocalDateTime dataCriacao;
    public String categoria;
    public Double avaliacaoMedia;
    public List<String> aulas = new ArrayList<>();
}
