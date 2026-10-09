package br.com.bb.bbdemy.modules.catalog.resource;

import br.com.bb.bbdemy.modules.catalog.dto.CursoCatalogoDTO;
import br.com.bb.bbdemy.modules.catalog.service.CursoService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/api/v1/courses")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class CursoResource {

    private static final int MAX_PAGE_SIZE = 100;

    @Inject
    CursoService cursoService;

    @GET
    public List<CursoCatalogoDTO> listar(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("10") int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException(
                    "page deve ser maior ou igual a zero e size deve estar entre 1 e " + MAX_PAGE_SIZE + ".");
        }
        return cursoService.listarPublicados(page, size);
    }
}
