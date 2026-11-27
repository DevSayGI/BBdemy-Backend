package com.example.demo.resource;

import com.example.demo.dto.ForumRespostaRequest;
import com.example.demo.dto.ForumTopicoRequest;
import com.example.demo.dto.ForumTopicoResponse;
import com.example.demo.service.ForumService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/cursos/{courseId}/forum/topicos")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class ForumResource {

    @Inject
    ForumService forumService;

    @GET
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public List<ForumTopicoResponse> listar(@PathParam("courseId") String courseId) {
        return forumService.listar(courseId);
    }

    @POST
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response criar(
            @PathParam("courseId") String courseId,
            ForumTopicoRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(forumService.criar(courseId, request))
                .build();
    }

    @POST
    @Path("/{topicId}/respostas")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ForumTopicoResponse responder(
            @PathParam("courseId") String courseId,
            @PathParam("topicId") String topicId,
            ForumRespostaRequest request) {
        return forumService.responder(courseId, topicId, request);
    }

    @PUT
    @Path("/{topicId}")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ForumTopicoResponse editarTopico(
            @PathParam("courseId") String courseId,
            @PathParam("topicId") String topicId,
            ForumTopicoRequest request) {
        return forumService.editarTopico(courseId, topicId, request);
    }

    @PUT
    @Path("/{topicId}/respostas/{respostaId}")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ForumTopicoResponse editarResposta(
            @PathParam("courseId") String courseId,
            @PathParam("topicId") String topicId,
            @PathParam("respostaId") String respostaId,
            ForumRespostaRequest request) {
        return forumService.editarResposta(courseId, topicId, respostaId, request);
    }

    @DELETE
    @Path("/{topicId}")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response excluirTopico(
            @PathParam("courseId") String courseId,
            @PathParam("topicId") String topicId) {
        forumService.excluirTopico(courseId, topicId);
        return Response.noContent().build();
    }

    @DELETE
    @Path("/{topicId}/respostas/{respostaId}")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ForumTopicoResponse excluirResposta(
            @PathParam("courseId") String courseId,
            @PathParam("topicId") String topicId,
            @PathParam("respostaId") String respostaId) {
        return forumService.excluirResposta(courseId, topicId, respostaId);
    }

    @PATCH
    @Path("/{topicId}/resolvido")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ForumTopicoResponse alternarResolvido(
            @PathParam("courseId") String courseId,
            @PathParam("topicId") String topicId) {
        return forumService.alternarResolvido(courseId, topicId);
    }

    @PATCH
    @Path("/{topicId}/respostas/{respostaId}/oficial")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ForumTopicoResponse alternarRespostaOficial(
            @PathParam("courseId") String courseId,
            @PathParam("topicId") String topicId,
            @PathParam("respostaId") String respostaId) {
        return forumService.alternarRespostaOficial(courseId, topicId, respostaId);
    }
}
