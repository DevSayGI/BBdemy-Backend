package com.example.demo.resource;

import com.example.demo.dto.ProgressoRequest;
import com.example.demo.dto.ProgressoResponse;
import com.example.demo.service.ProgressoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

// BE-12: progresso do usuário autenticado num curso, nas rotas que o front chama
// (aprendizado.service.ts). O usuário vem do token, nunca da URL.
@Path("/alunos/me/cursos/{courseId}/progresso")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class ProgressoResource {

    @Inject
    ProgressoService progressoService;

    @GET
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ProgressoResponse obter(@PathParam("courseId") String courseId) {
        return progressoService.obter(courseId);
    }

    @PUT
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ProgressoResponse registrar(@PathParam("courseId") String courseId, ProgressoRequest request) {
        return progressoService.registrar(courseId, request);
    }
}
