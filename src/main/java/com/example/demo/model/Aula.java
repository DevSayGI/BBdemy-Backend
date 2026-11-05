package com.example.demo.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.bson.types.ObjectId;

public class Aula {

    public ObjectId id;
    public String titulo;
    public int ordem;
    public Instant dataCriacao;
    public List<Conteudo> conteudos = new ArrayList<>();
}
