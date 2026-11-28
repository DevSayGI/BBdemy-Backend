package com.example.demo.resource;

import com.example.demo.dto.FeedbackRecomendacaoDTO;
import com.example.demo.model.Usuario;
import com.example.demo.service.FeedbackRecomendacaoService;

import io.quarkus.security.identity.SecurityIdentity;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;

@Path("/feedback")
public class FeedbackRecomendacaoResource {

    @Inject
    FeedbackRecomendacaoService service;

    @POST
    @Path("/recomendacao")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response registrarFeedback(

            FeedbackRecomendacaoDTO dto,

            @Context SecurityIdentity identity) {

        Usuario usuario =
                Usuario.find(
                        "email",
                        identity.getPrincipal().getName())
                        .firstResult();

        return Response.ok(
                service.registrar(
                        usuario,
                        dto))
                .build();
    }
}