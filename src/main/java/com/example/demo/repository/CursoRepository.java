package com.example.demo.repository;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import io.quarkus.mongodb.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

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
