package com.example.demo.resource;

import com.example.demo.dto.CursoCatalogoDTO;
import com.example.demo.dto.CursoCreateRequest;
import com.example.demo.dto.CursoDetalheResponse;
import com.example.demo.dto.CursoSemelhanteResponse;
import com.example.demo.dto.VerificarSemelhantesRequest;
import com.example.demo.dto.AvaliarCursoRequest;
import com.example.demo.dto.AvaliacaoResponse;
import com.example.demo.dto.VisualizacaoResponse;
import com.example.demo.service.AvaliacaoService;
import com.example.demo.service.CursoDetalheService;
import com.example.demo.service.CursoService;
import com.example.demo.service.SimilaridadeCursoService;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@Path("/cursos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class CursoResource {

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public Response adicionar(CursoCreateRequest request) {
        var resposta = cursoService.salvar(request, null);
        return Response.status(Response.Status.CREATED)
                .entity(resposta)
                .build();
    }

    private static final int MAX_PAGE_SIZE = 100;

    @Inject
    CursoService cursoService;

    @Inject
    SimilaridadeCursoService similaridadeCursoService;

    @Inject
    AvaliacaoService avaliacaoService;

    @GET
    public List<CursoCatalogoDTO> listar(
            @QueryParam("page") Integer page,
            @QueryParam("size") Integer size,
            @QueryParam("nome") String nome,
            @QueryParam("categoria") String categoria,
            @QueryParam("autor") String autor,
            @QueryParam("assunto") String assunto) {
        if ((page != null && page < 0)
                || (size != null && (size < 1 || size > MAX_PAGE_SIZE))) {
            throw new BadRequestException(
                    "page deve ser maior ou igual a zero e size deve estar entre 1 e " + MAX_PAGE_SIZE + ".");
        }
        return cursoService.listarPublicados(page, size, nome, categoria, autor, assunto);
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public CursoDetalheResponse editar(@PathParam("id") String id, CursoCreateRequest request) {
        return cursoService.salvar(request, id);
    }

    @POST
    @Path("/semelhantes")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed({"PROFESSOR", "ADMIN"})
    public List<CursoSemelhanteResponse> semelhantes(VerificarSemelhantesRequest request) {
        return similaridadeCursoService.buscarSemelhantes(request);
    }

    @POST
    @Path("/{courseId}/visualizacoes")
    @PermitAll
    public VisualizacaoResponse registrarVisualizacao(@PathParam("courseId") String courseId) {
        return cursoService.registrarVisualizacao(courseId);
    }

    @POST
    @Path("/{courseId}/avaliacoes")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Response avaliar(
            @PathParam("courseId") String courseId,
            AvaliarCursoRequest request) {
        AvaliacaoResponse resposta = avaliacaoService.avaliar(courseId, request);
        return Response.status(Response.Status.CREATED)
                .entity(resposta)
                .build();
    }

    @GET
    @Path("/{courseId}/avaliacoes/minha")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public Map<String, Boolean> jaAvaliei(@PathParam("courseId") String courseId) {
        return Map.of("avaliado", avaliacaoService.jaAvaliou(courseId));
    }

    @Inject
    CursoDetalheService cursoDetalheService;

    // Só funcionários autenticados veem os detalhes (história 2.2.1).
    @GET
    @Path("/{id}")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public CursoDetalheResponse detalhar(@PathParam("id") String id) {
        return cursoDetalheService.buscar(id, identity);
    }

    @Inject
    SecurityIdentity identity;

}