package com.example.demo.repository;

import com.example.demo.model.Avaliacao;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class AvaliacaoRepository implements PanacheMongoRepository<Avaliacao> {

    @PostConstruct
    void criarIndiceUnicoPorCursoEUsuario() {
        mongoCollection().createIndex(
                Indexes.ascending("cursoId", "usuarioId"),
                new IndexOptions().unique(true));
    }

    public Avaliacao buscar(String cursoId, String usuarioId) {
        return find("cursoId = ?1 and usuarioId = ?2", cursoId, usuarioId).firstResult();
    }

    public List<Avaliacao> listarPorCurso(String cursoId) {
        return list("cursoId", cursoId);
    }
}
