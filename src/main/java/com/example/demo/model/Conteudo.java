package com.example.demo.model;

import java.time.Instant;
import java.util.List;
import org.bson.types.ObjectId;

public class Conteudo {

    public ObjectId id;
    public String titulo;
    public Tipo tipo;
    public int ordem;
    public String urlMaterial;
    public int duracaoSegundos;
    public String resumo;
    public List<Float> embedding;
    public Instant dataCriacao;

    public enum Tipo {
        VIDEO,
        TEXTO,
        QUIZ,
        EXERCICIO
    }
}
