package com.example.demo.resource;

import com.example.demo.dto.FeedbackRecomendacaoDTO;
import com.example.demo.model.Usuario;
import com.example.demo.service.AcessoCursoService;
import com.example.demo.service.FeedbackRecomendacaoService;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;

@Path("/alunos/me/recomendacoes")
public class FeedbackRecomendacaoResource {

    @Inject
    FeedbackRecomendacaoService service;

    @Inject
    AcessoCursoService acessoCursoService;

    @POST
    @Path("/{cursoId}/feedback")
    @RolesAllowed({ "ALUNO", "PROFESSOR", "ADMIN" })
    public Response registrarFeedback(
            @PathParam("cursoId") String cursoId,
            FeedbackRecomendacaoDTO dto) {
        Usuario usuario = acessoCursoService.usuarioAutenticado();
        service.registrar(usuario, cursoId, dto);
        return Response.noContent().build();
    }
}