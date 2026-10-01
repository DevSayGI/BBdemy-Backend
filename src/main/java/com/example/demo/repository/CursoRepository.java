package com.example.demo.repository;

import com.example.demo.model.Curso;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CursoRepository implements PanacheMongoRepository<Curso> {
    // Métodos customizados podem ser adicionados aqui
}
