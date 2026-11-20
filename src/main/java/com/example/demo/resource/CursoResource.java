package com.example.demo.resource;

import com.example.demo.dto.CursoCatalogoDTO;
import com.example.demo.dto.CursoCreateRequest;
import com.example.demo.dto.CursoDetalheResponse;
import com.example.demo.model.Curso;
import com.example.demo.model.CursoStatus;
import com.example.demo.model.Curso;
import com.example.demo.repository.CursoRepository;
import com.example.demo.service.CursoDetalheService;
import com.example.demo.service.CursoService;

import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

import org.bson.types.ObjectId;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;


@Path("/cursos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class CursoResource {

    @Inject
    CursoRepository cursoRepository;

    @POST
    public void adicionar(CursoCreateRequest request) {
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
    @RolesAllowed({ "ALUNO", "PROFESSOR", "ADMIN" })
    public CursoDetalheResponse detalhar(@PathParam("id") String id) {
        return cursoDetalheService.buscarPublicado(id);
    }

    @PUT
    @Path("/{id}/submit-review")
    @RolesAllowed({ "PROFESSOR", "ADMIN" })
    public Response solicitarRevisao(
            @PathParam("id") String id,
            @Context SecurityIdentity identity) {
        return Response.ok(cursoService.solicitarRevisao(id, identity)).build();
    }

    @PUT
    @Path("/{id}/approve")
    @RolesAllowed({ "ADMIN" })
    public Response aprovarCurso(
            @PathParam("id") String id) {

        Curso curso = Curso.findById(new ObjectId(id));

        if (curso == null) {
            throw new NotFoundException("Curso não encontrado");
        }

       curso.status = CursoStatus.PUBLISHED;

        curso.update();

        return Response.ok(curso).build();
    }

    @PUT
    @Path("/{id}/reject")
    @RolesAllowed({ "ADMIN" })
    public Response rejeitarCurso(
            @PathParam("id") String id) {

        Curso curso = Curso.findById(new ObjectId(id));

        if (curso == null) {
            throw new NotFoundException("Curso não encontrado");
        }

       curso.status = CursoStatus.REJECTED;

        curso.update();

        return Response.ok(curso).build();
    }

    @PUT
    @Path("/{id}/archive")
    @RolesAllowed({ "ADMIN" })
    public Response arquivarCurso(
            @PathParam("id") String id) {

        Curso curso = Curso.findById(id);

        if (curso == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .build();
        }

        curso.status = CursoStatus.ARCHIVED;

        curso.update();

        return Response.ok(curso).build();
    }

    @GET
    @Path("/catalogo")
    @PermitAll
    public List<Curso> catalogo() {

        return cursoRepository.listarCatalogo();
    }
}
