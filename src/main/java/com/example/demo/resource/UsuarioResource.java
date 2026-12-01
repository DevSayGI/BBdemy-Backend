package com.example.demo.resource;

import com.example.demo.dto.ErroResponse;
import com.example.demo.dto.UsuarioDTO;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.dto.SaldoPontosResponse;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.service.PerfilRecomendacaoService;
import com.example.demo.service.UsuarioService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;

@Path("/usuario")
@Produces(MediaType.APPLICATION_JSON)
public class UsuarioResource {

    @Inject
    UsuarioService usuarioService;

    @Inject
    CursoRepository cursoRepository;

    // Lista todos os usuários: só ADMIN
    @GET
    @RolesAllowed("ADMIN")
    public List<UsuarioResponse> listar() {
        List<Usuario> usuarios = Usuario.listAll();
        return usuarios.stream().map(UsuarioResponse::de).toList();
    }

    // Consulta o perfil do usuário autenticado
    @GET
    @Path("/me")
    @RolesAllowed({ "ALUNO", "PROFESSOR", "ADMIN" })
    public Response getProfile(@Context SecurityContext ctx) {
        Usuario usuario = usuarioService.buscarPorEmail(ctx.getUserPrincipal().getName());
        if (usuario == null) {
            return ErroResponse.resposta(Response.Status.NOT_FOUND, "Usuário não encontrado");
        }
        return Response.ok(UsuarioResponse.de(usuario)).build();
    }

    @GET
    @Path("/me/pontos")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response getSaldoPontos(@Context SecurityContext ctx) {
        Usuario usuario = usuarioService.buscarPorEmail(ctx.getUserPrincipal().getName());
        if (usuario == null) {
            return ErroResponse.resposta(Response.Status.NOT_FOUND, "Usuário não encontrado");
        }

        List<SaldoPontosResponse.CursoResumo> cursos = cursoRepository.find("autorId", usuario.id.toString())
                .list()
                .stream()
                .map(curso -> new SaldoPontosResponse.CursoResumo(
                        curso.id == null ? null : curso.id.toString(),
                        curso.titulo,
                        curso.visualizacoes == null ? 0L : curso.visualizacoes,
                        curso.avaliacaoMedia,
                        curso.pontuacaoTotal == null ? 0 : curso.pontuacaoTotal))
                .toList();
        return Response.ok(new SaldoPontosResponse(
                usuario.id.toString(),
                usuario.nome,
                usuario.pontos == null ? 0 : usuario.pontos,
                cursos)).build();
    }

    // Atualiza o perfil do usuário autenticado (nome, área, interesses e categorias favoritas;
    // pontos e perfil de acesso não são editáveis aqui)
    @PUT
    @Path("/me")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed({ "ALUNO", "PROFESSOR", "ADMIN" })
    public Response updateProfile(@Context SecurityContext ctx, UsuarioDTO dto) {
        Usuario usuario = usuarioService.buscarPorEmail(ctx.getUserPrincipal().getName());
        if (usuario == null) {
            return ErroResponse.resposta(Response.Status.NOT_FOUND, "Usuário não encontrado");
        }
        if (dto == null || dto.getNome() == null || dto.getNome().isBlank()) {
            return ErroResponse.resposta(Response.Status.BAD_REQUEST, "Nome inválido");
        }
        usuario.nome = dto.getNome().trim();

        // Campos de perfil (BE-14): só mudam quando vierem no JSON
        if (dto.getArea() != null) {
            usuario.area = dto.getArea().isBlank() ? null : dto.getArea().trim();
        }
        if (dto.getInteresses() != null) {
            usuario.interesses = PerfilRecomendacaoService.limpar(dto.getInteresses());
        }
        if (dto.getCategoriasFavoritas() != null) {
            usuario.categoriasFavoritas = PerfilRecomendacaoService.limpar(dto.getCategoriasFavoritas());
        }

        usuario.update();
        return Response.ok(UsuarioResponse.de(usuario)).build();
    }
}
