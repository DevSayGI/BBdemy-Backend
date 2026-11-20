package com.example.demo.resource;

import com.example.demo.dto.ForumRespostaRequest;
import com.example.demo.dto.ForumTopicoRequest;
import com.example.demo.dto.ForumTopicoResponse;
import com.example.demo.service.ForumService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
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
}
