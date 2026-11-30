package com.example.demo.resource;

import com.example.demo.ai.RecomendacaoService;
import com.example.demo.dto.RecomendacaoResponse;
import com.example.demo.model.FeedbackRecomendacao;
import com.example.demo.repository.FeedbackRecomendacaoRepository;
import com.example.demo.service.AcessoCursoService;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// BE-15: recomendações para o usuário autenticado (rota que o front chama em aprendizado.service.ts).
@Path("/alunos/me/recomendacoes")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class RecomendacaoResource {

    private static final int LIMITE_MAXIMO = 20;

    @Inject
    RecomendacaoService recomendacaoService;

    @Inject
    AcessoCursoService acessoCursoService;

    @Inject
    FeedbackRecomendacaoRepository feedbackRepository;

    @GET
    @RolesAllowed({ "ALUNO", "PROFESSOR", "ADMIN" })
    public List<RecomendacaoResponse> listar(
            @QueryParam("limite") @DefaultValue("5") int limite) {
        if (limite < 1 || limite > LIMITE_MAXIMO) {
            throw new BadRequestException("limite deve estar entre 1 e " + LIMITE_MAXIMO + ".");
        }

        String usuarioId = acessoCursoService.usuarioAutenticado().id.toString();
        Map<String, Boolean> votosPorCurso = new HashMap<>();
        for (FeedbackRecomendacao feedback : feedbackRepository.list("usuarioId", usuarioId)) {
            if (feedback.cursoId != null && feedback.util != null) {
                votosPorCurso.put(feedback.cursoId, feedback.util);
            }
        }

        return recomendacaoService.recomendar(limite).stream()
                .map(recomendacao -> new RecomendacaoResponse(
                        recomendacao.id(),
                        recomendacao.titulo(),
                        recomendacao.categoria(),
                        recomendacao.motivo(),
                        recomendacao.origem(),
                        votosPorCurso.get(recomendacao.id())))
                .toList();
    }
}