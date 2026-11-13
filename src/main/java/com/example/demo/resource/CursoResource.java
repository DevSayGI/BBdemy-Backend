package com.example.demo.resource;

import com.example.demo.dto.CursoCatalogoDTO;
import com.example.demo.dto.CursoCreateRequest;
import com.example.demo.dto.CursoDetalheResponse;
import com.example.demo.dto.CursoResponse;
import com.example.demo.model.Curso;
import com.example.demo.repository.CursoRepository;
import com.example.demo.service.CursoDetalheService;
import com.example.demo.service.CursoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@Path("/cursos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class CursoResource {

    @Inject
    CursoRepository cursoRepository;

    @POST
    public Response adicionar(CursoCreateRequest request) {
        if (request == null
                || request.titulo() == null
                || request.titulo().isBlank()) {
            throw new BadRequestException("O título do curso é obrigatório.");
        }

        Curso curso = new Curso();
        curso.titulo = request.titulo().trim();
        curso.descricao = request.descricao();
        curso.autorId = request.autorId();
        curso.categoria = request.categoria();
        cursoRepository.persist(curso);
        return Response.status(Response.Status.CREATED)
                .entity(CursoResponse.from(curso))
                .build();
    }

    private static final int MAX_PAGE_SIZE = 100;

    @Inject
    CursoService cursoService;

    @GET
    public List<CursoCatalogoDTO> listar(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("12") int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException(
                    "page deve ser maior ou igual a zero e size deve estar entre 1 e " + MAX_PAGE_SIZE + ".");
        }
        return cursoService.listarPublicados(page, size);
    }

    @Inject
    CursoDetalheService cursoDetalheService;

    // Só funcionários autenticados veem os detalhes (história 2.2.1).
    @GET
    @Path("/{id}")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public CursoDetalheResponse detalhar(@PathParam("id") String id) {
        return cursoDetalheService.buscarPublicado(id);
    }


}