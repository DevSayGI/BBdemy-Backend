package com.example.demo.repository;

import com.example.demo.model.Inscricao;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class InscricaoRepository implements PanacheMongoRepository<Inscricao> {

    public boolean existeParaUsuarioECurso(String usuarioId, String cursoId) {
        return count("usuarioId = ?1 and cursoId = ?2", usuarioId, cursoId) > 0;
    }

    public Inscricao buscar(String usuarioId, String cursoId) {
        return find("usuarioId = ?1 and cursoId = ?2", usuarioId, cursoId).firstResult();
    }

    public long contarPorCurso(String cursoId) {
        return count("cursoId", cursoId);
    }
}
