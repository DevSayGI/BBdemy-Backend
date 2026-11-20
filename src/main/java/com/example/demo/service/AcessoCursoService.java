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

// Regras de quem pode ver os conteúdos de um curso (BE-11). Mesma regra do fórum (BE-10A):
// ADMIN vê qualquer curso, PROFESSOR vê os cursos que criou e os demais precisam estar inscritos.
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

    // Só cursos publicados pela curadoria ficam disponíveis para inscrição.
    public Curso buscarCursoAprovado(String courseId) {
        Curso curso = buscarCurso(courseId);
        if (!estaPublicado(curso)) {
            throw new NotFoundException("Curso não encontrado.");
        }
        return curso;
    }

    public boolean estaPublicado(Curso curso) {
        return curso.status != null && curso.status.canonico() == StatusCurso.PUBLICADO;
    }

    // Usuário do token; null se o token não corresponde a um usuário cadastrado.
    public Usuario usuarioAtual() {
        if (identity.isAnonymous()) {
            return null;
        }
        String email = identity.getPrincipal().getName();
        return email == null
                ? null
                : Usuario.find("email", email.trim().toLowerCase()).firstResult();
    }

    public Usuario usuarioAutenticado() {
        Usuario usuario = usuarioAtual();
        if (usuario == null) {
            throw new ForbiddenException("Usuário autenticado não está cadastrado.");
        }
        return usuario;
    }

    public boolean estaInscrito(Usuario usuario, Curso curso) {
        return usuario != null
                && inscricaoRepository.existeParaUsuarioECurso(usuario.id.toString(), curso.id.toString());
    }

    public boolean podeAcessarConteudo(Usuario usuario, Curso curso) {
        if (identity.hasRole("ADMIN")) {
            return true;
        }
        if (usuario == null) {
            return false;
        }
        if (identity.hasRole("PROFESSOR") && usuario.id.toString().equals(curso.autorId)) {
            return true;
        }
        return estaInscrito(usuario, curso);
    }
}
