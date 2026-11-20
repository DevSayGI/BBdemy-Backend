package com.example.demo.service;

import com.example.demo.dto.ProgressoRequest;
import com.example.demo.dto.ProgressoResponse;
import com.example.demo.model.Aula;
import com.example.demo.model.Curso;
import com.example.demo.model.Progresso;
import com.example.demo.model.StatusProgresso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.ProgressoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

// Controle de progresso do aluno (BE-12), no contrato do front (aprendizado/LEIAME.md).
// O progresso é contado por aula: percentual = aulas concluídas / total de aulas do curso.
@ApplicationScoped
public class ProgressoService {

    @Inject
    AcessoCursoService acessoCursoService;

    @Inject
    ProgressoRepository progressoRepository;

    // GET /alunos/me/cursos/{id}/progresso
    public ProgressoResponse obter(String courseId) {
        Curso curso = acessoCursoService.buscarCurso(courseId);
        Usuario usuario = usuarioInscrito(curso);
        return calcular(curso, buscarOuCriar(usuario, curso));
    }

    // PUT /alunos/me/cursos/{id}/progresso
    public ProgressoResponse registrar(String courseId, ProgressoRequest request) {
        if (request == null || request.aulaId() == null || request.aulaId().isBlank()) {
            throw new BadRequestException("Informe o aulaId.");
        }
        Curso curso = acessoCursoService.buscarCurso(courseId);
        if (!acessoCursoService.estaPublicado(curso)) {
            throw new NotFoundException("Curso não encontrado.");
        }
        Usuario usuario = usuarioInscrito(curso);

        String aulaId = request.aulaId().trim();
        boolean aulaExiste = aulasOrdenadas(curso).stream()
                .anyMatch(aula -> aulaId.equals(idDa(aula)));
        if (!aulaExiste) {
            throw new BadRequestException("Aula não encontrada neste curso.");
        }

        Progresso progresso = buscarOuCriar(usuario, curso);
        Instant agora = Instant.now();
        if (progresso.iniciadoEm == null) {
            progresso.iniciadoEm = agora;
        }
        progresso.ultimaAulaId = aulaId;

        // Concluir de novo não duplica; concluida = false só registra o acesso.
        Set<String> concluidas = new LinkedHashSet<>(
                progresso.aulasConcluidas == null ? List.of() : progresso.aulasConcluidas);
        if (Boolean.TRUE.equals(request.concluida())) {
            concluidas.add(aulaId);
        }
        progresso.aulasConcluidas = new ArrayList<>(concluidas);
        progresso.atualizadoEm = agora;

        ProgressoResponse resposta = calcular(curso, progresso);
        progresso.percentual = resposta.percentual();
        progresso.status = resposta.status();
        if (progresso.status == StatusProgresso.CONCLUIDO && progresso.concluidoEm == null) {
            progresso.concluidoEm = agora;
        }
        progressoRepository.persistOrUpdate(progresso);
        return calcular(curso, progresso);
    }

    // Chamado na inscrição (BE-11): o progresso nasce em 0%, "não iniciado".
    public void criarSeNaoExistir(String usuarioId, String cursoId) {
        if (progressoRepository.buscar(usuarioId, cursoId) == null) {
            progressoRepository.persist(Progresso.novo(usuarioId, cursoId));
        }
    }

    // Mesmo cálculo do front (calcularProgresso em aprendizado.service.ts), sempre sobre as aulas atuais do curso.
    public ProgressoResponse calcular(Curso curso, Progresso progresso) {
        List<Aula> aulas = aulasOrdenadas(curso);
        List<String> idsDasAulas = aulas.stream().map(ProgressoService::idDa).toList();

        // Aulas removidas do curso deixam de contar.
        List<String> concluidas = (progresso.aulasConcluidas == null ? List.<String>of() : progresso.aulasConcluidas)
                .stream()
                .distinct()
                .filter(idsDasAulas::contains)
                .toList();

        int total = aulas.size();
        int percentual = total == 0 ? 0 : (int) Math.round(concluidas.size() * 100.0 / total);
        Aula proxima = aulas.stream()
                .filter(aula -> !concluidas.contains(idDa(aula)))
                .findFirst()
                .orElse(null);

        StatusProgresso status;
        if (total > 0 && concluidas.size() == total) {
            status = StatusProgresso.CONCLUIDO;
        } else if (concluidas.isEmpty() && progresso.ultimaAulaId == null) {
            status = StatusProgresso.NAO_INICIADO;
        } else {
            status = StatusProgresso.EM_ANDAMENTO;
        }

        return new ProgressoResponse(
                curso.id.toString(),
                percentual,
                concluidas,
                total,
                total - concluidas.size(),
                null, // as aulas ainda não têm módulo; o front mostra "Conteúdo do curso"
                proxima == null ? null : idDa(proxima),
                proxima == null ? null : proxima.titulo,
                progresso.ultimaAulaId,
                progresso.atualizadoEm,
                status,
                status == StatusProgresso.CONCLUIDO ? progresso.concluidoEm : null);
    }

    // Só quem está inscrito tem progresso. A sala de aula do front inscreve o aluno antes de chamar estas rotas.
    private Usuario usuarioInscrito(Curso curso) {
        Usuario usuario = acessoCursoService.usuarioAutenticado();
        if (!acessoCursoService.estaInscrito(usuario, curso)) {
            throw new ForbiddenException("Inscreva-se no curso para registrar o progresso.");
        }
        return usuario;
    }

    // Inscrições feitas antes do BE-12 não têm progresso salvo; ele é criado na primeira consulta.
    private Progresso buscarOuCriar(Usuario usuario, Curso curso) {
        Progresso progresso = progressoRepository.buscar(usuario.id.toString(), curso.id.toString());
        if (progresso == null) {
            progresso = Progresso.novo(usuario.id.toString(), curso.id.toString());
            progressoRepository.persist(progresso);
        }
        return progresso;
    }

    private static List<Aula> aulasOrdenadas(Curso curso) {
        return curso.aulas == null
                ? List.of()
                : curso.aulas.stream()
                        .filter(Objects::nonNull)
                        .filter(aula -> aula.id != null)
                        .sorted(Comparator.comparingInt(aula -> aula.ordem))
                        .toList();
    }

    private static String idDa(Aula aula) {
        return aula.id.toString();
    }
}
