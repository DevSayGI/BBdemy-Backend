package com.example.demo.resource;

import com.example.demo.dto.CursoDTO;
import com.example.demo.model.Curso;
import com.example.demo.model.CursoStatus;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.service.CursoService;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import jakarta.ws.rs.PathParam;

    @Path("/cursos")
    @Produces(MediaType.APPLICATION_JSON)
    @Consumes(MediaType.APPLICATION_JSON)
    public class CursoResource {

    @Inject
    CursoRepository cursoRepository;
    @Inject
    CursoService cursoService;


    @GET
    public List<Curso> listar() {
        return cursoRepository.listAll();
    }

    @POST
    @Path ("")
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public Response criarCurso(
        CursoDTO dto,
        @Context SecurityIdentity identity) {

    String email = identity.getPrincipal().getName();

    Usuario autor = Usuario.find("email", email).firstResult();

    if (autor == null) {
        return Response.status(Response.Status.NOT_FOUND)
                .entity(Map.of("error", "Autor não encontrado"))
                .build();
    }

    Curso curso = cursoService.criarCurso(dto, autor.id.toString());

    return Response.status(Response.Status.CREATED)
            .entity(curso)
            .build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public Response editarCurso(
        @PathParam("id") String id,
        CursoDTO dto,
        @Context SecurityIdentity identity) {

    Curso curso = Curso.findById(id);

    if (curso == null) {
        return Response.status(Response.Status.NOT_FOUND)
                .entity(Map.of("error", "Curso não encontrado"))
                .build();
    }

    String email = identity.getPrincipal().getName();

    Usuario usuario = Usuario.find("email", email).firstResult();

    if (!curso.autorId.equals(usuario.id.toString())) {
        return Response.status(Response.Status.FORBIDDEN)
                .entity(Map.of("error", "Você não pode editar este curso"))
                .build();
    }

    if (dto.titulo != null && !dto.titulo.isBlank()) {
        curso.titulo = dto.titulo;
    }

    if (dto.descricao != null && !dto.descricao.isBlank()) {
        curso.descricao = dto.descricao;
    }

    if (dto.categoria != null && !dto.categoria.isBlank()) {
        curso.categoria = dto.categoria;
    }

    curso.update();

    return Response.ok(curso).build();
}

    @PUT
    @Path("/{id}/publish")
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public Response publicarCurso(
        @PathParam("id") String id) {

    Curso curso = Curso.findById(id);

    if (curso == null) {
        return Response.status(Response.Status.NOT_FOUND)
                .build();
    }

    curso.status = CursoStatus.PUBLICADO;

    curso.update();

    return Response.ok(curso).build();
}


}
