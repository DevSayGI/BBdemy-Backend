package com.example.demo.service;

import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import org.bson.types.ObjectId;

// Regras de quem pode ver um curso (BE-11). Mesma regra do fórum (BE-10A):
// ADMIN vê qualquer curso, PROFESSOR vê os cursos que criou e ALUNO precisa estar inscrito.
@ApplicationScoped
public class AcessoCursoService {

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    SecurityIdentity identity;

    public Curso buscarCurso(String courseId) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }
        Curso curso = cursoRepository.findById(new ObjectId(courseId));
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }
        return curso;
    }

    // Só cursos aprovados na curadoria ficam disponíveis para inscrição.
    public Curso buscarCursoAprovado(String courseId) {
        Curso curso = buscarCurso(courseId);
        if (curso.status != StatusCurso.APROVADO) {
            throw new NotFoundException("Curso não encontrado.");
        }
        return curso;
    }

    public Usuario usuarioAutenticado() {
        String email = identity.getPrincipal().getName();
        Usuario usuario = email == null
                ? null
                : Usuario.find("email", email.trim().toLowerCase()).firstResult();
        if (usuario == null) {
            throw new ForbiddenException("Usuário autenticado não está cadastrado.");
        }
        return usuario;
    }

    // Garante que o usuário pode ver as aulas e materiais do curso.
    // ADMIN e o professor autor também veem cursos ainda em revisão (para a curadoria e a pré-visualização).
    // Para os demais, um curso não aprovado se comporta como inexistente (404), igual ao catálogo.
    public void validarAcessoAoConteudo(Usuario usuario, Curso curso) {
        boolean admin = identity.hasRole("ADMIN");
        boolean autor = identity.hasRole("PROFESSOR") && usuario.id.toString().equals(curso.autorId);
        if (admin || autor) {
            return;
        }
        if (curso.status != StatusCurso.APROVADO) {
            throw new NotFoundException("Curso não encontrado.");
        }
        if (inscricaoRepository.existeParaUsuarioECurso(usuario.id.toString(), curso.id.toString())) {
            return;
        }
        throw new ForbiddenException("Você precisa se inscrever no curso para acessar os conteúdos.");
    }
}
