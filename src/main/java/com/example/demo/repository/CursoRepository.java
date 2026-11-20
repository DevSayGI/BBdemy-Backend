package com.example.demo.repository;

import com.example.demo.model.Curso;
import com.example.demo.model.CursoStatus;
import com.example.demo.model.Curso;
import java.util.List;

import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.mongodb.panache.PanacheQuery;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CursoRepository implements PanacheMongoRepository<Curso> {

    public PanacheQuery<Curso> findPublished() {

        return find("status", CursoStatus.PUBLISHED);
    }

    public List<Curso> listarCatalogo() {

    return find(
            "status",
            CursoStatus.PUBLISHED).list();
}

}