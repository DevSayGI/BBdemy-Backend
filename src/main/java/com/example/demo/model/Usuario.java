package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;

public class Usuario extends PanacheMongoEntity {

    public String nome;
    public String email;
    public String matricula;

    // Senha deve ser armazenada com hash (ex: bcrypt)
    public String passwordHash;

    // Perfil de acesso
    public Perfil perfil;

    // Exemplo de campo adicional para gamificação ou métricas
    public Integer pontos;
}
