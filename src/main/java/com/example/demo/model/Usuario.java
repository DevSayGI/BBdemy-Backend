package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.util.ArrayList;
import java.util.List;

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

    // Dados de perfil usados na recomendação (BE-14)
    public String area;
    public List<String> interesses = new ArrayList<>();
    public List<String> categoriasFavoritas = new ArrayList<>();
}
