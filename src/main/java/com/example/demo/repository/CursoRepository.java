package com.example.demo.repository;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.mongodb.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CursoRepository implements PanacheMongoRepository<Curso> {

    public PanacheQuery<Curso> findPublished() {
        return find("status", StatusCurso.APROVADO);
    }

    public PanacheQuery<Curso> findPending() {
        return find("status", StatusCurso.PENDENTE);
    }
}
