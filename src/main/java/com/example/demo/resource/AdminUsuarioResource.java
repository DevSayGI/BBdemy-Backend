package com.example.demo.resource;

import com.example.demo.dto.AtualizarPerfilRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.service.UsuarioService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/admin/usuarios")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class AdminUsuarioResource {

    @Inject
    UsuarioService usuarioService;

    @PUT
    @Path("/{id}/perfil")
    @RolesAllowed("ADMIN")
    public UsuarioResponse alterarPerfil(@PathParam("id") String id, AtualizarPerfilRequest request) {
        if (request == null || request.perfil() == null) {
            throw new BadRequestException("Informe um perfil válido.");
        }
        return UsuarioResponse.de(usuarioService.alterarPerfil(id, request.perfil()));
    }
}
