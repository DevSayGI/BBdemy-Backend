package com.example.demo.repository;

import com.example.demo.model.ForumTopico;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.mongodb.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ForumTopicoRepository implements PanacheMongoRepository<ForumTopico> {

    public PanacheQuery<ForumTopico> listarDoCurso(String cursoId) {
        return find("cursoId", cursoId);
    }
}
