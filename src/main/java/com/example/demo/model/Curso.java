package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class Curso extends PanacheMongoEntity {
    public String titulo;
    public String descricao;
    public String autorId;
    public List<Aula> aulas = new ArrayList<>();
    public List<MaterialCurso> materiais = new ArrayList<>();
    public String categoria;
    public Double avaliacaoMedia;
    public StatusCurso status = StatusCurso.RASCUNHO;
    public Instant criadoEm = Instant.now();
    public Instant enviadoEm;
    public String motivoRejeicao;
}
