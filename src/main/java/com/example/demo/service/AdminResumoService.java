package com.example.demo.service;

import com.example.demo.dto.ResumoAdminResponse;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class AdminResumoService {

    @Inject
    CursoRepository cursoRepository;

    public ResumoAdminResponse obter() {
        return new ResumoAdminResponse(
                cursoRepository.findPublished().count(),
                Usuario.count(),
                cursoRepository.findPending().count());
    }
}
