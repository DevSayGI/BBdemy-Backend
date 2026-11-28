package com.example.demo.resource;

import com.example.demo.service.RecomendacaoService;
import com.example.demo.dto.RecomendacaoResponse;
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
import java.util.List;
import com.example.demo.dto.CursoRecomendadoDTO;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;

import io.quarkus.security.identity.SecurityIdentity;

import jakarta.ws.rs.core.Context;

// BE-15: recomendações para o usuário autenticado (rota que o front chama em aprendizado.service.ts).
@Path("/alunos/me/recomendacoes")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class RecomendacaoResource {

    private static final int LIMITE_MAXIMO = 20;

    @Inject
    CursoRepository cursoRepository;

        @Inject
        RecomendacaoService recomendacaoService;

    // Padrão de 5 itens: a seção 2.4.1 avalia as cinco primeiras recomendações.
   
/* /@GET
    @RolesAllowed({ "ALUNO", "PROFESSOR", "ADMIN" })
    public List<RecomendacaoResponse> listar(@QueryParam("limite") @DefaultValue("5") int limite) {
        if (limite < 1 || limite > LIMITE_MAXIMO) {
            throw new BadRequestException("limite deve estar entre 1 e " + LIMITE_MAXIMO + ".");
        }
        return recomendacaoService.recomendar(limite);
    } */
   
    @GET
    @Path("/cursos")
    @RolesAllowed({ "ALUNO", "PROFESSOR", "ADMIN" })
    public List<CursoRecomendadoDTO> recomendacoes(
            @Context SecurityIdentity identity) {

        String email = identity.getPrincipal()
                .getName();

        Usuario usuario = Usuario.find(
                "email",
                email).firstResult();

        List<Curso> cursos = cursoRepository.listAll()
                .stream()
                .filter(c -> c.status == StatusCurso.PUBLICADO)
                .toList();

        return recomendacaoService
                .recomendarComFallback(
                        usuario,
                        cursos);
    }
}