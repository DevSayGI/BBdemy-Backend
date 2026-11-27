package com.example.demo.resource;

import com.example.demo.model.Usuario;
import com.example.demo.service.PerfilRecomendacaoService;
import com.example.demo.service.UsuarioService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.Map;

// Dados de perfil e histórico do usuário logado para a recomendação (BE-14)
@Path("/recomendacoes/perfil")
@Produces(MediaType.APPLICATION_JSON)
public class PerfilRecomendacaoResource {

    @Inject
    PerfilRecomendacaoService perfilRecomendacaoService;

    @Inject
    UsuarioService usuarioService;

    @GET
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response perfil(@Context SecurityContext ctx) {
        Usuario usuario = usuarioService.buscarPorEmail(ctx.getUserPrincipal().getName());
        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Usuário não encontrado"))
                    .build();
        }
        return Response.ok(perfilRecomendacaoService.obterDadosUsuario(usuario)).build();
    }
}
