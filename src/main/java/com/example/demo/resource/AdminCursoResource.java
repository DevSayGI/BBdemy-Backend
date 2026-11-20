package com.example.demo.resource;

import com.example.demo.dto.CursoPendenteResponse;
import com.example.demo.service.CuradoriaService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/admin/cursos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class AdminCursoResource {

    @Inject
    CuradoriaService curadoriaService;

    @GET
    @RolesAllowed({"ADMIN"})
    public List<CursoPendenteResponse> listarPorStatus(
            @QueryParam("status") @DefaultValue("EM_REVISAO") String status) {
        return curadoriaService.listar(status);
    }
}
