package com.example.demo.resource;

import com.example.demo.dto.ConteudoCursoResponse;
import com.example.demo.dto.InscricaoResponse;
import com.example.demo.service.InscricaoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

// BE-11: inscrição no curso e acesso às aulas e materiais (seção 3.4 do documento).
@Path("/api/v1/courses/{courseId}")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class AcessoConteudoResource {

    @Inject
    InscricaoService inscricaoService;

    // 201 na primeira inscrição; 200 se o usuário já estava inscrito.
    @POST
    @Path("/enroll")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response inscrever(@PathParam("courseId") String courseId) {
        InscricaoService.Resultado resultado = inscricaoService.inscrever(courseId);
        Response.Status status = resultado.nova() ? Response.Status.CREATED : Response.Status.OK;
        return Response.status(status)
                .entity(InscricaoResponse.from(resultado.inscricao()))
                .build();
    }

    @GET
    @Path("/contents")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public ConteudoCursoResponse listarConteudos(@PathParam("courseId") String courseId) {
        return inscricaoService.listarConteudos(courseId);
    }
}
