package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import io.quarkus.mongodb.panache.common.MongoEntity;
import java.time.Instant;

@MongoEntity(collection = "avaliacoes")
public class Avaliacao extends PanacheMongoEntity {

    public String cursoId;
    public String usuarioId;
    public Integer nota;
    public String comentario;
    public Integer pontosGerados;
    public Instant criadoEm = Instant.now();
}
