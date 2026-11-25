package com.example.demo.resource;

import com.example.demo.dto.RecomendacaoPerfilDTO;
import com.example.demo.model.Usuario;
import com.example.demo.service.PerfilRecomendacaoService;

import io.quarkus.security.identity.SecurityIdentity;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;

@Path("/recomendacoes")
public class RecomendacaoResource {

    @Inject
    PerfilRecomendacaoService perfilRecomendacaoService;

    @GET
    @Path("/perfil")
    @RolesAllowed({"ALUNO","PROFESSOR","ADMIN"})
    public RecomendacaoPerfilDTO perfil(
            @Context SecurityIdentity identity) {

        String email =
                identity.getPrincipal().getName();

        Usuario usuario =
                Usuario.find("email", email)
                        .firstResult();

        return perfilRecomendacaoService
                .obterDadosUsuario(usuario);
    }
}