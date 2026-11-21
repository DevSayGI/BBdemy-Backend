package com.example.demo.resource;

import com.example.demo.dto.CursoHistoricoResponse;
import com.example.demo.service.HistoricoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

// BE-13: histórico de cursos do usuário autenticado (rota que o front chama em aprendizado.service.ts).
@Path("/alunos/me/cursos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class HistoricoResource {

    @Inject
    HistoricoService historicoService;

    @GET
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public List<CursoHistoricoResponse> listar() {
        return historicoService.listar();
    }
}
