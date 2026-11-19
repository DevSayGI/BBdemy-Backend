package com.example.demo.dto;

import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import java.time.Instant;

public record CursoDoProfessorResponse(
        String id,
        String titulo,
        String status,
        String categoria,
        Instant enviadoEm,
        long alunosInscritos,
        Double avaliacaoMedia) {

    public static CursoDoProfessorResponse from(Curso curso, long alunosInscritos) {
        StatusCurso status = curso.status == null ? StatusCurso.RASCUNHO : curso.status.canonico();
        return new CursoDoProfessorResponse(
                curso.id == null ? null : curso.id.toString(),
                curso.titulo,
                status.name(),
                curso.categoria,
                curso.enviadoEm,
                alunosInscritos,
                curso.avaliacaoMedia);
    }
}
