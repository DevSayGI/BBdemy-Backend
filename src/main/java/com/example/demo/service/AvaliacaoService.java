package com.example.demo.service;

import com.example.demo.dto.AvaliarCursoRequest;
import com.example.demo.dto.AvaliacaoResponse;
import com.example.demo.model.Avaliacao;
import com.example.demo.model.Curso;
import com.example.demo.model.Progresso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.AvaliacaoRepository;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import com.example.demo.repository.ProgressoRepository;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.util.List;
import org.bson.types.ObjectId;

@ApplicationScoped
public class AvaliacaoService {

    @Inject
    CursoRepository cursoRepository;

    @Inject
    AvaliacaoRepository avaliacaoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    ProgressoRepository progressoRepository;

    @Inject
    PontuacaoService pontuacaoService;

    @Inject
    SecurityIdentity identity;

    public boolean jaAvaliou(String courseId) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }
        if (cursoRepository.findById(new ObjectId(courseId)) == null) {
            throw new NotFoundException("Curso não encontrado.");
        }

        Usuario aluno = usuarioAutenticado();
        return avaliacaoRepository.buscar(courseId, aluno.id.toString()) != null;
    }

    public AvaliacaoResponse avaliar(String courseId, AvaliarCursoRequest request) {
        if (request == null || request.nota() == null || request.nota() < 1 || request.nota() > 5) {
            throw new BadRequestException("A nota da avaliação deve ser um valor entre 1 e 5.");
        }
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }

        Curso curso = cursoRepository.findById(new ObjectId(courseId));
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }

        Usuario aluno = usuarioAutenticado();
        String usuarioId = aluno.id.toString();
        if (!inscricaoRepository.existeParaUsuarioECurso(usuarioId, courseId)) {
            throw new ForbiddenException("Inscreva-se no curso antes de avaliá-lo.");
        }

        Progresso progresso = progressoRepository.buscar(usuarioId, courseId);
        if (progresso == null || progresso.status != com.example.demo.model.StatusProgresso.CONCLUIDO) {
            throw new BadRequestException("Conclua o curso antes de avaliá-lo.");
        }

        if (avaliacaoRepository.buscar(courseId, usuarioId) != null) {
            throw new ClientErrorException(
                    "Você já avaliou este curso.",
                    Response.Status.CONFLICT);
        }

        if (curso.autorId == null || !ObjectId.isValid(curso.autorId)) {
            throw new NotFoundException("O criador do curso não foi encontrado.");
        }
        Usuario criador = Usuario.findById(new ObjectId(curso.autorId));
        if (criador == null) {
            throw new NotFoundException("O criador do curso não foi encontrado.");
        }

        List<Avaliacao> anteriores = avaliacaoRepository.listarPorCurso(courseId);
        int pontosGanhos = pontuacaoService.calcularPontos(request.nota());
        Instant agora = Instant.now();
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.cursoId = courseId;
        avaliacao.usuarioId = usuarioId;
        avaliacao.nota = request.nota();
        avaliacao.comentario = request.comentario();
        avaliacao.pontosGerados = pontosGanhos;
        avaliacao.criadoEm = agora;

        long somaNotas = anteriores.stream()
                .mapToLong(anterior -> anterior.nota == null ? 0 : anterior.nota)
                .sum() + request.nota();
        curso.avaliacaoMedia = Math.round(somaNotas * 100.0 / (anteriores.size() + 1)) / 100.0;
        try {
            avaliacaoRepository.persist(avaliacao);
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY) {
                throw new ClientErrorException(
                        "Você já avaliou este curso.",
                        Response.Status.CONFLICT);
            }
            throw e;
        }
        pontuacaoService.adicionarPontos(curso, criador, pontosGanhos);

        return new AvaliacaoResponse(
                avaliacao.id == null ? null : avaliacao.id.toString(),
                courseId,
                usuarioId,
                avaliacao.nota,
                avaliacao.comentario,
                avaliacao.pontosGerados,
                avaliacao.criadoEm,
                curso.avaliacaoMedia,
                curso.pontuacaoTotal);
    }

    private Usuario usuarioAutenticado() {
        String email = identity.getPrincipal().getName();
        Usuario usuario = email == null
                ? null
                : Usuario.find("email", email.trim().toLowerCase()).firstResult();
        if (usuario == null) {
            throw new ForbiddenException("Usuário autenticado não está cadastrado.");
        }
        return usuario;
    }
}
