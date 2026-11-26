package com.example.demo.repository;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import org.bson.BsonNull;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.mongodb.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import org.bson.types.ObjectId;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.exists;
import static com.mongodb.client.model.Filters.or;

@ApplicationScoped
public class CursoRepository implements PanacheMongoRepository<Curso> {

    public PanacheQuery<Curso> findPublished() {
        return find("status in ?1", List.of("PUBLICADO", "APROVADO", "PUBLISHED"));
    }

    public PanacheQuery<Curso> findPending() {
        return find("status in ?1", List.of("EM_REVISAO", "PENDENTE"));
    }

    public PanacheQuery<Curso> findCandidatesForSimilarity() {
        return find("status in ?1", List.of(
                "PUBLICADO", "APROVADO", "PUBLISHED", "EM_REVISAO", "PENDENTE"));
    }

    public Curso incrementarVisualizacoes(ObjectId cursoId) {
        var collection = mongoCollection();
        collection.updateOne(
                and(
                        eq("_id", cursoId),
                        or(eq("visualizacoes", BsonNull.VALUE), exists("visualizacoes", false))),
                Updates.set("visualizacoes", 0L));
        return collection.findOneAndUpdate(
                eq("_id", cursoId),
                Updates.inc("visualizacoes", 1L),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
    }

    public PanacheQuery<Curso> findByStatus(StatusCurso status) {
        return switch (status.canonico()) {
            case PUBLICADO -> find("status in ?1", List.of("PUBLICADO", "APROVADO", "PUBLISHED"));
            case EM_REVISAO -> find("status in ?1", List.of("EM_REVISAO", "PENDENTE"));
            case RASCUNHO -> find("status in ?1", List.of("RASCUNHO", "DRAFT", "ARCHIVED"));
            case REJEITADO -> find("status", "REJEITADO");
            default -> find("status", status.canonico().name());
        };
    }
}
