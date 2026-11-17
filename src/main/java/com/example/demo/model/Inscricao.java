package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.time.Instant;

public class Inscricao extends PanacheMongoEntity {

    public String usuarioId;
    public String cursoId;
    public Instant criadoEm = Instant.now();
}
