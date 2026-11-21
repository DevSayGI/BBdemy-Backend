package com.example.demo.resource;

import com.example.demo.dto.CursoCatalogoDTO;
import com.example.demo.dto.CursoCreateRequest;
import com.example.demo.dto.CursoDetalheResponse;
import com.example.demo.model.Curso;
import com.example.demo.repository.CursoRepository;
import com.example.demo.service.CursoDetalheService;
import com.example.demo.service.CursoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import jakarta.inject.Inject;
import java.util.List;
import java.util.stream.Collectors;

@Path("/cursos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class CursoResource {

    @Inject
    CursoRepository cursoRepository;


    @GET
    public Response listarCursos(
        @QueryParam("nome") String nome,
        @QueryParam("categoria") String categoria,
        @QueryParam("autor") String autor,
        @QueryParam("assunto") String assunto
    ) {
        List<Curso> cursos = cursoRepository.listAll();

        if (nome != null && !nome.isBlank()) {
            cursos = cursos.stream()
                .filter(c -> c.titulo.toLowerCase().contains(nome.toLowerCase()))
                .collect(Collectors.toList());
        }
        if (categoria != null && !categoria.isBlank()) {
            cursos = cursos.stream()
                .filter(c -> c.categoria.equalsIgnoreCase(categoria))
                .collect(Collectors.toList());
        }
        if (autor != null && !autor.isBlank()) {
            cursos = cursos.stream()
                .filter(c -> c.autorId.equalsIgnoreCase(autor))
                .collect(Collectors.toList());
        }
        if (assunto != null && !assunto.isBlank()) {
            cursos = cursos.stream()
                .filter(c -> c.descricao.equalsIgnoreCase(assunto))
                .collect(Collectors.toList());
        }

        if (cursos.isEmpty()) {
            return Response.ok("{\"mensagem\":\"Nenhum curso encontrado\"}").build();
        }

        return Response.ok(cursos).build();
    }

    @POST
    public Response adicionar(Curso curso) {

        cursoRepository.persist(curso);
        return Response.status(Response.Status.CREATED).entity(curso).build();
    }

    private static final int MAX_PAGE_SIZE = 100;

    @Inject
    CursoService cursoService;

    @GET
    public List<CursoCatalogoDTO> listar(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("12") int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException(
                    "page deve ser maior ou igual a zero e size deve estar entre 1 e " + MAX_PAGE_SIZE + ".");
        }
        return cursoService.listarPublicados(page, size);
    }

    @Inject
    CursoDetalheService cursoDetalheService;

    // Só funcionários autenticados veem os detalhes (história 2.2.1).
    @GET
    @Path("/{id}")
    @RolesAllowed({"ALUNO", "PROFESSOR", "ADMIN"})
    public CursoDetalheResponse detalhar(@PathParam("id") String id) {
        return cursoDetalheService.buscarPublicado(id);
    }


}