package com.example.demo.resource;

import com.example.demo.dto.CursoDoProfessorResponse;
import com.example.demo.service.CursoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/instrutores/me/cursos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class InstrutorCursoResource {

    @Inject
    CursoService cursoService;

    @GET
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public List<CursoDoProfessorResponse> listarMeusCursos() {
        return cursoService.listarDoProfessorAutenticado();
    }
}
