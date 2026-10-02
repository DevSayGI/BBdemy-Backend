package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import org.bson.codecs.pojo.annotations.BsonId;

public class Usuario extends PanacheMongoEntity {

    @BsonId
    public String id;

    public String nome;
    public String email;

    // Senha deve ser armazenada com hash (ex: bcrypt)
    public String passwordHash;

    // Perfil de acesso
    public Role role;

    // Exemplo de campo adicional para gamificação ou métricas
    public Integer pontos;
}


