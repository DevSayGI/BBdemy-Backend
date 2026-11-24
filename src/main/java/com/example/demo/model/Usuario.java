package com.example.demo.model;

import java.util.ArrayList;
import java.util.List;

import javax.management.relation.Role;

import io.quarkus.mongodb.panache.PanacheMongoEntity;

public class Usuario extends PanacheMongoEntity {

    public String nome;
    public String email;
    public String matricula;
    public String area;
 // Exemplo de campo adicional para gamificação ou métricas
    public Integer pontos;
    
    public List<String> interesses = new ArrayList<>();
    public List<String> categoriasFavoritas = new ArrayList<>();
    // Senha deve ser armazenada com hash (ex: bcrypt)
    public String passwordHash;

    // Perfil de acesso
    public Perfil perfil;
    public Role role;
   
}
