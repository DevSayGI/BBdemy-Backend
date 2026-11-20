package com.example.demo.service;
import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.Curso;
import com.example.demo.model.CursoStatus;
import com.example.demo.model.Usuario;

import io.quarkus.panache.common.Page;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ForbiddenException;

import java.util.List;

import org.bson.types.ObjectId;

import com.example.demo.dto.CursoCatalogoDTO;
import com.example.demo.repository.CursoRepository;

@ApplicationScoped
public class CursoService {

    private static final int RESUMO_MAX_LENGTH = 160;

    @Inject
    CursoRepository cursoRepository;

    public List<CursoCatalogoDTO> listarPublicados(int page, int size) {
        return cursoRepository.findPublished()
                .page(Page.of(page, size))
                .list()
                .stream()
                .map(this::toCatalogoDTO)
                .toList();
    }

    private CursoCatalogoDTO toCatalogoDTO(Curso curso) {
        return new CursoCatalogoDTO(
                curso.id == null ? null : curso.id.toString(),
                curso.titulo,
                resumir(curso.descricao),
                curso.autorId,
                curso.categoria,
                curso.avaliacaoMedia
            );
    }

    private String resumir(String descricao) {
        if (descricao == null || descricao.length() <= RESUMO_MAX_LENGTH) {
            return descricao;
        }
        return descricao.substring(0, RESUMO_MAX_LENGTH).stripTrailing() + "...";
    }

    public Curso solicitarRevisao(String cursoId,SecurityIdentity identity) {

    Curso curso = Curso.findById(new ObjectId(cursoId));

    if (curso == null) {
        throw new NotFoundException("Curso não encontrado");
    }

    String email = identity.getPrincipal().getName();

    Usuario professor = Usuario.find("email", email).firstResult();

    if (!curso.autorId.equals(professor.id.toString())) {

        throw new ForbiddenException("Você não pode enviar este curso para revisão");
    }

    validarCursoParaRevisao(curso);

    curso.status = CursoStatus.REVIEW;

    curso.update();

    return curso;
    }

    private void validarCursoParaRevisao(Curso curso) {

    if (curso.aulas == null || curso.aulas.isEmpty()) {

        throw new BadRequestException(
                "Curso deve possuir pelo menos uma aula");
    }

    for (Aula aula : curso.aulas) {

        if (aula.conteudos == null ||
            aula.conteudos.isEmpty()) {

            throw new BadRequestException(
                    "Toda aula deve possuir conteúdo");
        }

        boolean possuiVideo =
                aula.conteudos.stream()
                        .anyMatch(
                                conteudo ->
                                        conteudo.tipo ==
                                        Conteudo.Tipo.VIDEO
                        );

        if (!possuiVideo) {

            throw new BadRequestException(
                    "A aula '" + aula.titulo +
                    "' deve possuir pelo menos um vídeo");
        }
    }
}


}
