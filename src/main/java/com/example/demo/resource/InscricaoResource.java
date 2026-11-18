package com.example.demo.resource;

import com.example.demo.dto.InscricaoResponse;
import com.example.demo.service.InscricaoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

// BE-11: inscrição no curso, na rota que o front chama (POST /cursos/{id}/inscricoes).
@Path("/cursos/{courseId}/inscricoes")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class InscricaoResource {

    @Inject
    InscricaoService inscricaoService;

    // 201 na primeira inscrição; 200 se o usuário já estava inscrito.
    @POST
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response inscrever(@PathParam("courseId") String courseId) {
        InscricaoService.Resultado resultado = inscricaoService.inscrever(courseId);
        Response.Status status = resultado.nova() ? Response.Status.CREATED : Response.Status.OK;
        return Response.status(status)
                .entity(InscricaoResponse.from(resultado.inscricao()))
                .build();
    }
}
