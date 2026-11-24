package com.example.demo.resource;

import com.example.demo.dto.RecomendacaoPerfilDTO;
import com.example.demo.model.Usuario;
import com.example.demo.service.RecomendacaoService;

import io.quarkus.security.identity.SecurityIdentity;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Context;

@Path("/recomendacoes")
public class RecomendacaoResource {

    @Inject
    RecomendacaoService recomendacaoService;

    @GET
    @Path("/perfil")
    public RecomendacaoPerfilDTO perfil(
            @Context SecurityIdentity identity) {

        String email =
                identity.getPrincipal().getName();

        Usuario usuario =
                Usuario.find("email", email).firstResult();

        return recomendacaoService
                .obterDadosUsuario(usuario);
    }
}