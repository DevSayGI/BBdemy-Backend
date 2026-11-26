package com.example.demo.resource;

import com.example.demo.dto.CursoResponse;
import com.example.demo.dto.CursoSemelhanteResponse;
import com.example.demo.dto.RejeitarCursoRequest;
import com.example.demo.service.CuradoriaService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/cursos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class CuradoriaResource {

    @Inject
    CuradoriaService curadoriaService;

    @GET
    @Path("/pendentes")
    @RolesAllowed({"ADMIN"})
    public List<CursoResponse> listarPendentes() {
        return curadoriaService.listarPendentes();
    }

    @GET
    @Path("/{courseId}/semelhantes")
    @RolesAllowed({"ADMIN"})
    public List<CursoSemelhanteResponse> semelhantes(@PathParam("courseId") String courseId) {
        return curadoriaService.cursosSemelhantes(courseId);
    }

    @POST
    @Path("/{courseId}/aprovar")
    @RolesAllowed({"ADMIN"})
    public CursoResponse aprovar(@PathParam("courseId") String courseId) {
        return curadoriaService.aprovar(courseId);
    }

    @POST
    @Path("/{courseId}/rejeitar")
    @RolesAllowed({"ADMIN"})
    @Consumes(MediaType.APPLICATION_JSON)
    public CursoResponse rejeitar(
            @PathParam("courseId") String courseId,
            RejeitarCursoRequest request) {
        return curadoriaService.rejeitar(courseId, request == null ? null : request.motivo());
    }
}
