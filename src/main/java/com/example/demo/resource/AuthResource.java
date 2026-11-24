package com.example.demo.resource;

import com.example.demo.dto.LoginDTO;
import com.example.demo.dto.TokenResponse;
import com.example.demo.dto.UsuarioDTO;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.model.Usuario;
import com.example.demo.security.JwtUtils;
import com.example.demo.service.UsuarioService;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.Map;
import java.util.Optional;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    UsuarioService usuarioService;

    @POST
    @Path("/register")
    @PermitAll
    public Response register(UsuarioDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Corpo da requisição ausente");
        }
        if (usuarioService.emailExiste(dto.getEmail())) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of("error", "E-mail já cadastrado"))
                    .build();
        }
        if (usuarioService.matriculaExiste(dto.getMatricula())){
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of("error", "Matricula já cadastrada"))
                    .build();        
        }

        Usuario usuario = usuarioService.cadastrar(dto.getNome(), dto.getEmail(), dto.getSenha(), dto.getMatricula());
        return Response.status(Response.Status.CREATED)
                .entity(UsuarioResponse.de(usuario))
                .build();
    }

    @POST
    @Path("/login")
    @PermitAll
    public Response login(LoginDTO dto) {
        Optional<Usuario> usuario = (dto == null)
                ? Optional.empty()
                : usuarioService.autenticar(dto.login, dto.senha);

        if (usuario.isEmpty()) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("error", "Credenciais inválidas"))
                    .build();
        }
        String token = JwtUtils.generateToken(usuario.get().email, usuario.get().perfil.name());
        return Response.ok(new TokenResponse(token, "Bearer", JwtUtils.DURACAO_SEGUNDOS)).build();
    }

    @GET
    @Path("/me")
    @RolesAllowed({"ALUNO","PROFESSOR","ADMIN"})
    public Response me(@Context SecurityContext ctx) {
        Usuario usuario = usuarioService.buscarPorEmail(ctx.getUserPrincipal().getName());
        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Usuário não encontrado"))
                    .build();
        }
        return Response.ok(UsuarioResponse.de(usuario)).build();
    }

    @GET
    @Path("/usuario/me")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response meUsuario(@Context SecurityIdentity identity) {
        String email = identity.getPrincipal().getName();
        Usuario usuario = Usuario.find("email", email).firstResult();

        if (usuario == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Usuário não encontrado"))
                    .build();
        }

        return Response.ok(UsuarioResponse.de(usuario)).build();
    }
}

//Recursos REST (Endpoints)
