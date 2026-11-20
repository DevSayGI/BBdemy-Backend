package com.example.demo.repository;

import com.example.demo.model.Progresso;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ProgressoRepository implements PanacheMongoRepository<Progresso> {

    public Progresso buscar(String usuarioId, String cursoId) {
        return find("usuarioId = ?1 and cursoId = ?2", usuarioId, cursoId).firstResult();
    }
}
