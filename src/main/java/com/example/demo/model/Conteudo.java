package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.time.Instant;
import org.bson.types.ObjectId;

public class Conteudo extends PanacheMongoEntity {

    public ObjectId cursoId;
    public String titulo;
    public Tipo tipo;
    public int ordem;
    public String urlMaterial;
    public int duracaoSegundos;
    public String resumo;
    public float[] embedding;
    public Instant dataCriacao;

    public enum Tipo {
        VIDEO,
        TEXTO,
        QUIZ,
        EXERCICIO
    }
}
