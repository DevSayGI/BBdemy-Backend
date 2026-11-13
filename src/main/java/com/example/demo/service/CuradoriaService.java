package com.example.demo.service;

import com.example.demo.dto.CursoResponse;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import com.example.demo.repository.CursoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import org.bson.types.ObjectId;

@ApplicationScoped
public class CuradoriaService {

    @Inject
    CursoRepository cursoRepository;

    public List<CursoResponse> listarPendentes() {
        return cursoRepository.findPending()
                .list()
                .stream()
                .map(CursoResponse::from)
                .toList();
    }

    public CursoResponse aprovar(String courseId) {
        return atualizarStatus(courseId, StatusCurso.APROVADO);
    }

    public CursoResponse rejeitar(String courseId) {
        return atualizarStatus(courseId, StatusCurso.REJEITADO);
    }

    private CursoResponse atualizarStatus(String courseId, StatusCurso status) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }

        Curso curso = cursoRepository.findById(new ObjectId(courseId));
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }

        if (curso.status != StatusCurso.PENDENTE) {
            throw new BadRequestException("Somente cursos em revisão podem ser avaliados.");
        }

        curso.status = status;
        cursoRepository.update(curso);
        return CursoResponse.from(curso);
    }
}
