package com.example.demo.service;

import com.example.demo.dto.CursoResponse;
import com.example.demo.dto.CursoPendenteResponse;
import com.example.demo.model.Curso;
import com.example.demo.dto.CursoSemelhanteResponse;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.time.Instant;
import java.util.List;
import org.bson.types.ObjectId;
import org.jboss.logging.Logger;

@ApplicationScoped
public class CuradoriaService {

    private static final Logger LOG = Logger.getLogger(CuradoriaService.class);

    @Inject
    CursoRepository cursoRepository;

    @Inject
    SecurityIdentity identity;

    @Inject
    SimilaridadeCursoService similaridadeCursoService;

    public List<CursoSemelhanteResponse> cursosSemelhantes(String courseId) {
        return similaridadeCursoService.buscarSemelhantesPorCurso(courseId);
    }

    public List<CursoResponse> listarPendentes() {
        return cursoRepository.findPending()
                .list()
                .stream()
                .map(curso -> CursoResponse.from(curso, buscarSemelhantesOuVazio(curso)))
                .toList();
    }

    public List<CursoPendenteResponse> listar(String statusRecebido) {
        StatusCurso status = StatusCurso.deApi(statusRecebido);
        return cursoRepository.findByStatus(status)
                .list()
                .stream()
                .map(curso -> paraPendente(
                        curso,
                        status == StatusCurso.EM_REVISAO ? buscarSemelhantesOuVazio(curso) : List.of()))
                .toList();
    }

    public CursoResponse aprovar(String courseId) {
        return atualizarStatus(courseId, StatusCurso.PUBLICADO);
    }

    public CursoResponse rejeitar(String courseId, String motivo) {
        if (motivo == null || motivo.trim().length() < 10) {
            throw new BadRequestException("O motivo da rejeição deve ter ao menos 10 caracteres.");
        }
        return atualizarStatus(courseId, StatusCurso.REJEITADO, motivo.trim());
    }

    private CursoResponse atualizarStatus(String courseId, StatusCurso status) {
        return atualizarStatus(courseId, status, null);
    }

    private CursoResponse atualizarStatus(String courseId, StatusCurso status, String motivo) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }

        Curso curso = cursoRepository.findById(new ObjectId(courseId));
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }

        if (curso.status == null || curso.status.canonico() != StatusCurso.EM_REVISAO) {
            throw new BadRequestException("Somente cursos em revisão podem ser avaliados.");
        }

        curso.status = status;
        curso.motivoRejeicao = motivo;
        curso.registrarEvento(
                status == StatusCurso.PUBLICADO ? "APROVADO" : "REJEITADO",
                Instant.now(),
                nomeCurador(),
                motivo);
        cursoRepository.update(curso);
        return CursoResponse.from(curso);
    }

    private CursoPendenteResponse paraPendente(
            Curso curso,
            List<CursoSemelhanteResponse> cursosSemelhantes) {
        Usuario autor = curso.autorId == null || !ObjectId.isValid(curso.autorId)
                ? null
                : Usuario.findById(new ObjectId(curso.autorId));
        Curso.EventoHistorico decisao = curso.historico == null
                ? null
                : curso.historico.stream()
                        .filter(evento -> "APROVADO".equals(evento.tipo) || "REJEITADO".equals(evento.tipo))
                        .reduce((anterior, atual) -> atual)
                        .orElse(null);
        return new CursoPendenteResponse(
                curso.id == null ? null : curso.id.toString(),
                curso.titulo,
                autor == null ? "" : autor.nome,
                autor == null || autor.matricula == null ? "" : autor.matricula,
                "",
                curso.enviadoEm != null ? curso.enviadoEm : curso.criadoEm,
                decisao == null ? null : decisao.em,
                decisao == null ? null : decisao.por,
                curso.motivoRejeicao,
                cursosSemelhantes);
    }

    private List<CursoSemelhanteResponse> buscarSemelhantesOuVazio(Curso curso) {
        if (curso.id == null) {
            return List.of();
        }
        try {
            return similaridadeCursoService.buscarSemelhantes(
                    curso.titulo,
                    curso.descricao,
                    curso.categoria,
                    curso.id.toString());
        } catch (Exception e) {
            LOG.warn("Falha ao consultar cursos semelhantes para a listagem da curadoria; exibindo lista vazia.", e);
            return List.of();
        }
    }

    private String nomeCurador() {
        String email = identity.getPrincipal().getName();
        Usuario curador = email == null
                ? null
                : Usuario.find("email", email.trim().toLowerCase()).firstResult();
        return curador == null || curador.nome == null || curador.nome.isBlank() ? "Curadoria" : curador.nome;
    }
}
