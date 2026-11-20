package com.example.demo.service;

import com.example.demo.dto.CursoHistoricoResponse;
import com.example.demo.dto.ProgressoResponse;
import com.example.demo.model.Curso;
import com.example.demo.model.Inscricao;
import com.example.demo.model.Progresso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import com.example.demo.repository.ProgressoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bson.types.ObjectId;

// Histórico de cursos do usuário (BE-13): todos os cursos em que ele se inscreveu,
// com o progresso de cada um (não iniciado, em andamento e concluído).
@ApplicationScoped
public class HistoricoService {

    @Inject
    AcessoCursoService acessoCursoService;

    @Inject
    ProgressoService progressoService;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    ProgressoRepository progressoRepository;

    @Inject
    CursoRepository cursoRepository;

    // GET /alunos/me/cursos: do último acesso para o mais antigo, como o front pede.
    public List<CursoHistoricoResponse> listar() {
        Usuario usuario = acessoCursoService.usuarioAutenticado();
        String usuarioId = usuario.id.toString();

        List<Inscricao> inscricoes = inscricaoRepository.list("usuarioId", usuarioId);
        if (inscricoes.isEmpty()) {
            return List.of();
        }

        Map<String, Progresso> progressos = progressoRepository.list("usuarioId", usuarioId).stream()
                .collect(Collectors.toMap(p -> p.cursoId, Function.identity(), (a, b) -> a));

        List<ObjectId> idsDosCursos = inscricoes.stream()
                .map(inscricao -> inscricao.cursoId)
                .filter(id -> id != null && ObjectId.isValid(id))
                .distinct()
                .map(ObjectId::new)
                .toList();
        Map<String, Curso> cursos = cursoRepository.list("_id in ?1", idsDosCursos).stream()
                .collect(Collectors.toMap(c -> c.id.toString(), Function.identity()));

        return inscricoes.stream()
                .map(inscricao -> inscricao.cursoId)
                .distinct()
                .map(cursos::get)
                .filter(Objects::nonNull) // curso apagado sai do histórico
                .map(curso -> item(curso, progressos.get(curso.id.toString()), usuarioId))
                .sorted(Comparator.comparing(
                        (CursoHistoricoResponse item) -> item.progresso().atualizadoEm(),
                        Comparator.nullsLast(Comparator.<Instant>reverseOrder())))
                .toList();
    }

    private CursoHistoricoResponse item(Curso curso, Progresso progresso, String usuarioId) {
        // Inscrições feitas antes do BE-12 não têm progresso salvo: aparecem como "não iniciado".
        Progresso atual = progresso == null ? Progresso.novo(usuarioId, curso.id.toString()) : progresso;
        if (progresso == null) {
            atual.atualizadoEm = null;
        }
        ProgressoResponse resposta = progressoService.calcular(curso, atual);
        return new CursoHistoricoResponse(curso.id.toString(), curso.titulo, curso.categoria, resposta);
    }
}
