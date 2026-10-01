package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;

public class Usuario extends PanacheMongoEntity {
    public String nome;
    public String email;
    public Integer pontos;
}
