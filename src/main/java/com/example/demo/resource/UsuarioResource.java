package com.example.demo.resource;

import java.util.Map;
import com.example.demo.dto.UsuarioDTO;
import com.example.demo.model.Usuario;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Context;
import io.quarkus.security.identity.SecurityIdentity;


@Path("/usuario")
public class UsuarioResource {

    // Consulta perfil do usuário autenticado
    @GET
    @Path("/me")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getProfile(@Context SecurityIdentity identity) {
        String email = identity.getPrincipal().getName();
        Usuario usuario = Usuario.find("email", email).firstResult();

        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                           .entity(Map.of("error", "Usuário não encontrado"))
                           .build();
        }

        return Response.ok(usuario).build();
    }

    // Atualiza perfil do usuário autenticado
    @PUT
    @Path("/me")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response updateProfile(@Context SecurityIdentity identity, UsuarioDTO dto) {
        String email = identity.getPrincipal().getName();
        Usuario usuario = Usuario.find("email", email).firstResult();

        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                           .entity(Map.of("error", "Usuário não encontrado"))
                           .build();
        }

        if (dto.getNome() == null || dto.getNome().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                           .entity(Map.of("error", "Nome inválido"))
                           .build();
        }

        usuario.nome = dto.getNome();
        usuario.pontos = dto.getPontos();
        usuario.update();

        return Response.ok(usuario).build();
    }
}
