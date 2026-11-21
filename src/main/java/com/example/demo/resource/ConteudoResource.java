package com.example.demo.resource;

import com.example.demo.dto.ConteudoRequest;
import com.example.demo.dto.ConteudoResponse;
import com.example.demo.model.Conteudo;
import com.example.demo.service.ConteudoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/v1/courses/{courseId}/aulas/{aulaId}/contents")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class ConteudoResource {

    @Inject
    ConteudoService conteudoService;

    @POST
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public Response criar(
            @PathParam("courseId") String courseId,
            @PathParam("aulaId") String aulaId,
            ConteudoRequest request) {
        Conteudo conteudo = conteudoService.adicionarConteudo(courseId, aulaId, request);
        return Response.status(Response.Status.CREATED)
                .entity(ConteudoResponse.from(conteudo))
                .build();
    }
}
