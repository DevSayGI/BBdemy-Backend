package com.example.demo.resource;

import com.example.demo.dto.UsuarioDTO;
import com.example.demo.dto.LoginDTO;
import com.example.demo.model.Usuario;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Context;
import io.quarkus.security.identity.SecurityIdentity;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @POST
    @Path("/register")
    public Response register(UsuarioDTO dto) {
        // lógica de registro
        return Response.ok().build();
    }

    @POST
    @Path("/login")
    public Response login(LoginDTO dto) {
        // lógica de login
        return Response.ok().build();
    }

    @GET
    @Path("/me")
    @RolesAllowed({"ALUNO","PROFESSOR","ADMIN"})
    public Response me(@Context SecurityIdentity identity) {
        String email = identity.getPrincipal().getName();
        Usuario usuario = Usuario.find("email", email).firstResult();

        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                           .entity("{\"error\":\"Usuário não encontrado\"}")
                           .build();
        }

        return Response.ok(usuario).build();
    }
}
