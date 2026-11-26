package com.example.demo.resource;

import com.example.demo.dto.ResumoAdminResponse;
import com.example.demo.service.AdminResumoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/admin/resumo")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
public class AdminResumoResource {

    @Inject
    AdminResumoService adminResumoService;

    @GET
    @RolesAllowed("ADMIN")
    public ResumoAdminResponse obter() {
        return adminResumoService.obter();
    }
}
