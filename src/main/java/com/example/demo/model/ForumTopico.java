package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ForumTopico extends PanacheMongoEntity {

    public String cursoId;
    public String titulo;
    public String texto;
    public String autorId;
    public String autorNome;
    public Perfil autorPerfil;
    public Instant criadoEm;
    public boolean resolvido;
    public List<ForumResposta> respostas = new ArrayList<>();
}
