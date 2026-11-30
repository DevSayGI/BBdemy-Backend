package com.example.demo.model;

import java.time.Instant;

import io.quarkus.mongodb.panache.PanacheMongoEntity;

public class FeedbackRecomendacao extends PanacheMongoEntity {

    public String usuarioId;

    public String cursoId;

    public Boolean util;

    public String origem;

    public Instant dataCriacao = Instant.now();
}