package com.example.demo.service;

import com.example.demo.dto.ForumRespostaRequest;
import com.example.demo.dto.ForumTopicoRequest;
import com.example.demo.dto.ForumTopicoResponse;
import com.example.demo.model.Curso;
import com.example.demo.model.ForumResposta;
import com.example.demo.model.ForumTopico;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.ForumTopicoRepository;
import com.example.demo.repository.InscricaoRepository;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.bson.types.ObjectId;

@ApplicationScoped
public class ForumService {

    private static final int TITULO_MINIMO = 5;
    private static final int TITULO_MAXIMO = 120;
    private static final int TEXTO_MINIMO = 10;
    private static final int TEXTO_MAXIMO = 2000;
    private static final int RESPOSTA_MINIMA = 3;

    @Inject
    CursoRepository cursoRepository;

    @Inject
    ForumTopicoRepository forumTopicoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    SecurityIdentity identity;

    public List<ForumTopicoResponse> listar(String courseId) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);

        return forumTopicoRepository.listarDoCurso(curso.id.toString())
                .list()
                .stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(this::atividadeMaisRecente).reversed())
                .map(ForumTopicoResponse::from)
                .toList();
    }

    public ForumTopicoResponse criar(String courseId, ForumTopicoRequest request) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);
        validarTopico(request);

        ForumTopico topico = new ForumTopico();
        topico.cursoId = curso.id.toString();
        topico.titulo = request.titulo().trim();
        topico.texto = request.texto().trim();
        topico.autorId = usuario.id.toString();
        topico.autorNome = usuario.nome;
        topico.autorPerfil = usuario.perfil;
        topico.criadoEm = Instant.now();
        topico.resolvido = false;
        topico.respostas = new ArrayList<>();
        forumTopicoRepository.persist(topico);
        return ForumTopicoResponse.from(topico);
    }

    public ForumTopicoResponse responder(
            String courseId,
            String topicId,
            ForumRespostaRequest request) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);
        validarResposta(request);

        ForumTopico topico = buscarTopico(curso, topicId);

        ForumResposta resposta = new ForumResposta();
        resposta.id = new ObjectId().toString();
        resposta.autorId = usuario.id.toString();
        resposta.autorNome = usuario.nome;
        resposta.autorPerfil = usuario.perfil;
        resposta.texto = request.texto().trim();
        resposta.criadoEm = Instant.now();
        resposta.oficial = false;

        List<ForumResposta> respostas = topico.respostas == null
                ? new ArrayList<>()
                : new ArrayList<>(topico.respostas);
        respostas.add(resposta);
        topico.respostas = respostas;
        forumTopicoRepository.update(topico);
        return ForumTopicoResponse.from(topico);
    }

    public ForumTopicoResponse editarTopico(
            String courseId,
            String topicId,
            ForumTopicoRequest request) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);
        ForumTopico topico = buscarTopico(curso, topicId);
        validarTopico(request);
        if (!identity.hasRole("ADMIN") && !usuario.id.toString().equals(topico.autorId)) {
            throw new ForbiddenException("Somente o autor da discussão ou um administrador pode editá-la.");
        }

        topico.titulo = request.titulo().trim();
        topico.texto = request.texto().trim();
        forumTopicoRepository.update(topico);
        return ForumTopicoResponse.from(topico);
    }

    public ForumTopicoResponse editarResposta(
            String courseId,
            String topicId,
            String respostaId,
            ForumRespostaRequest request) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);
        ForumTopico topico = buscarTopico(curso, topicId);
        ForumResposta resposta = buscarResposta(topico, respostaId);
        validarResposta(request);
        if (!identity.hasRole("ADMIN") && !usuario.id.toString().equals(resposta.autorId)) {
            throw new ForbiddenException("Somente o autor da resposta ou um administrador pode editá-la.");
        }

        resposta.texto = request.texto().trim();
        forumTopicoRepository.update(topico);
        return ForumTopicoResponse.from(topico);
    }

    public void excluirTopico(String courseId, String topicId) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);

        ForumTopico topico = buscarTopico(curso, topicId);
        boolean autorTopico = usuario.id.toString().equals(topico.autorId);
        boolean professorAutorCurso = identity.hasRole("PROFESSOR")
                && usuario.id.toString().equals(curso.autorId);
        if (!identity.hasRole("ADMIN") && !autorTopico && !professorAutorCurso) {
            throw new ForbiddenException("Você não pode excluir esta discussão.");
        }
        forumTopicoRepository.delete(topico);
    }

    public ForumTopicoResponse excluirResposta(
            String courseId,
            String topicId,
            String respostaId) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);

        ForumTopico topico = buscarTopico(curso, topicId);
        ForumResposta resposta = buscarResposta(topico, respostaId);
        boolean autorResposta = usuario.id.toString().equals(resposta.autorId);
        boolean professorAutorCurso = identity.hasRole("PROFESSOR")
                && usuario.id.toString().equals(curso.autorId);
        if (!identity.hasRole("ADMIN") && !autorResposta && !professorAutorCurso) {
            throw new ForbiddenException("Você não pode excluir esta resposta.");
        }

        topico.respostas = new ArrayList<>(topico.respostas.stream()
                .filter(item -> item == null || !resposta.id.equals(item.id))
                .toList());
        forumTopicoRepository.update(topico);
        return ForumTopicoResponse.from(topico);
    }

    public ForumTopicoResponse alternarResolvido(String courseId, String topicId) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);

        ForumTopico topico = buscarTopico(curso, topicId);
        boolean autorTopico = usuario.id.toString().equals(topico.autorId);
        boolean professorAutorCurso = identity.hasRole("PROFESSOR")
                && usuario.id.toString().equals(curso.autorId);
        if (!identity.hasRole("ADMIN") && !autorTopico && !professorAutorCurso) {
            throw new ForbiddenException("Você não pode alterar o estado desta discussão.");
        }

        topico.resolvido = !topico.resolvido;
        forumTopicoRepository.update(topico);
        return ForumTopicoResponse.from(topico);
    }

    public ForumTopicoResponse alternarRespostaOficial(
            String courseId,
            String topicId,
            String respostaId) {
        Curso curso = buscarCursoAprovado(courseId);
        Usuario usuario = usuarioAutenticado();
        validarAcesso(usuario, curso);

        ForumTopico topico = buscarTopico(curso, topicId);
        ForumResposta resposta = buscarResposta(topico, respostaId);
        boolean professorAutorCurso = identity.hasRole("PROFESSOR")
                && usuario.id.toString().equals(curso.autorId);
        if (!identity.hasRole("ADMIN") && !professorAutorCurso) {
            throw new ForbiddenException("Somente o professor autor do curso ou um administrador pode marcar respostas oficiais.");
        }

        resposta.oficial = !resposta.oficial;
        if (resposta.oficial) {
            for (ForumResposta outra : topico.respostas) {
                if (outra != null && !resposta.id.equals(outra.id)) {
                    outra.oficial = false;
                }
            }
            topico.resolvido = true;
        }
        forumTopicoRepository.update(topico);
        return ForumTopicoResponse.from(topico);
    }

    private ForumTopico buscarTopico(Curso curso, String topicId) {
        if (topicId == null || !ObjectId.isValid(topicId)) {
            throw new BadRequestException("topicId deve ser um ObjectId válido.");
        }
        ForumTopico topico = forumTopicoRepository.findById(new ObjectId(topicId));
        if (topico == null || !curso.id.toString().equals(topico.cursoId)) {
            throw new NotFoundException("Discussão não encontrada neste curso.");
        }
        return topico;
    }

    private ForumResposta buscarResposta(ForumTopico topico, String respostaId) {
        if (respostaId == null || !ObjectId.isValid(respostaId)) {
            throw new BadRequestException("respostaId deve ser um ObjectId válido.");
        }
        if (topico.respostas != null) {
            for (ForumResposta resposta : topico.respostas) {
                if (resposta != null && respostaId.equals(resposta.id)) {
                    return resposta;
                }
            }
        }
        throw new NotFoundException("Resposta não encontrada nesta discussão.");
    }

    private Curso buscarCursoAprovado(String courseId) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }
        Curso curso = cursoRepository.findById(new ObjectId(courseId));
        if (curso == null
                || curso.status == null
                || curso.status.canonico() != StatusCurso.PUBLICADO) {
            throw new NotFoundException("Curso não encontrado.");
        }
        return curso;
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

    private void validarAcesso(Usuario usuario, Curso curso) {
        if (identity.hasRole("ADMIN")) {
            return;
        }
        if (identity.hasRole("PROFESSOR")
                && usuario.id.toString().equals(curso.autorId)) {
            return;
        }
        if (identity.hasRole("ALUNO")
                && inscricaoRepository.existeParaUsuarioECurso(
                        usuario.id.toString(),
                        curso.id.toString())) {
            return;
        }
        throw new ForbiddenException("Você não possui acesso a este curso.");
    }

    private void validarTopico(ForumTopicoRequest request) {
        if (request == null
                || request.titulo() == null
                || request.texto() == null) {
            throw new BadRequestException("Informe título e texto para a discussão.");
        }
        String titulo = request.titulo().trim();
        String texto = request.texto().trim();
        if (titulo.length() < TITULO_MINIMO || titulo.length() > TITULO_MAXIMO) {
            throw new BadRequestException(
                    "O título deve ter entre " + TITULO_MINIMO + " e " + TITULO_MAXIMO + " caracteres.");
        }
        if (texto.length() < TEXTO_MINIMO || texto.length() > TEXTO_MAXIMO) {
            throw new BadRequestException(
                    "O texto deve ter entre " + TEXTO_MINIMO + " e " + TEXTO_MAXIMO + " caracteres.");
        }
    }

    private void validarResposta(ForumRespostaRequest request) {
        if (request == null || request.texto() == null
                || request.texto().trim().length() < RESPOSTA_MINIMA
                || request.texto().trim().length() > TEXTO_MAXIMO) {
            throw new BadRequestException(
                    "A resposta deve ter entre " + RESPOSTA_MINIMA + " e " + TEXTO_MAXIMO + " caracteres.");
        }
    }

    private Instant atividadeMaisRecente(ForumTopico topico) {
        Instant atividade = topico.criadoEm == null ? Instant.MIN : topico.criadoEm;
        if (topico.respostas != null) {
            for (ForumResposta resposta : topico.respostas) {
                if (resposta != null && resposta.criadoEm != null && resposta.criadoEm.isAfter(atividade)) {
                    atividade = resposta.criadoEm;
                }
            }
        }
        return atividade;
    }
}
