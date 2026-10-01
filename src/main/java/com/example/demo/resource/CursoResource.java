package com.example.demo.resource;

import com.example.demo.model.Curso;
import com.example.demo.repository.CursoRepository;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import jakarta.inject.Inject;

@Path("/cursos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CursoResource {

    @Inject
    CursoRepository cursoRepository;

    @GET
    public List<Curso> listar() {
        return cursoRepository.listAll();
    }

    @POST
    public void adicionar(Curso curso) {
        cursoRepository.persist(curso);
    }
}
