package br.com.bb.bbdemy.modules.catalog.repository;

import br.com.bb.bbdemy.modules.catalog.model.Curso;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.mongodb.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CursoRepository implements PanacheMongoRepository<Curso> {

    public PanacheQuery<Curso> findPublished() {
        return find("status", Curso.Status.PUBLISHED);
    }
}
