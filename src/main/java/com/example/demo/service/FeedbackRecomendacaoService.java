package com.example.demo.service;

import com.example.demo.dto.FeedbackRecomendacaoDTO;
import com.example.demo.model.FeedbackRecomendacao;
import com.example.demo.model.Usuario;
import com.example.demo.repository.FeedbackRecomendacaoRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import java.time.Instant;
import java.util.Set;

@ApplicationScoped
public class FeedbackRecomendacaoService {

    private static final Set<String> ORIGENS_VALIDAS = Set.of("IA", "FALLBACK");

    @Inject
    FeedbackRecomendacaoRepository repository;

    @Inject
    AcessoCursoService acessoCursoService;

    public FeedbackRecomendacao registrar(
            Usuario usuario,
            String cursoId,
            FeedbackRecomendacaoDTO dto) {
        if (dto == null || dto.util() == null) {
            throw new BadRequestException("util deve ser true ou false.");
        }
        if (dto.origem() != null && !ORIGENS_VALIDAS.contains(dto.origem())) {
            throw new BadRequestException("origem deve ser IA ou FALLBACK.");
        }

        acessoCursoService.buscarCursoAprovado(cursoId);

        String usuarioId = usuario.id.toString();
        FeedbackRecomendacao feedback = repository
                .find("usuarioId = ?1 and cursoId = ?2", usuarioId, cursoId)
                .firstResult();
        boolean novo = feedback == null;
        if (novo) {
            feedback = new FeedbackRecomendacao();
            feedback.usuarioId = usuarioId;
            feedback.cursoId = cursoId;
        }

        feedback.util = dto.util();
        feedback.origem = dto.origem();
        feedback.dataCriacao = Instant.now();
        if (novo) {
            repository.persist(feedback);
        } else {
            repository.update(feedback);
        }

        return feedback;
    }
}
