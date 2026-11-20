package com.example.demo.ai;

import com.example.demo.dto.RecomendacaoResponse;
import com.example.demo.model.Curso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import com.example.demo.repository.InscricaoRepository;
import com.example.demo.service.AcessoCursoService;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bson.types.ObjectId;

// Recomendação de cursos (BE-15, história 2.2.6).
//
// Como funciona:
// 1. O histórico do usuário (cursos em que ele se inscreveu) vira um vetor: a média dos embeddings desses cursos.
// 2. Cada curso candidato é comparado com esse vetor (similaridade de cosseno).
// 3. Os mais parecidos vêm primeiro, sem deixar uma categoria dominar a lista (seção 2.4.1, diversidade).
// 4. Cada recomendação traz um motivo curto (seção 2.4.4, explicabilidade).
//
// Regras: só cursos publicados; nunca cursos em que o usuário já está inscrito (inclui os concluídos)
// nem os que ele mesmo criou. Sem histórico ou sem IA, usa o RecomendacaoFallbackService.
@ApplicationScoped
public class RecomendacaoService {

    // Máximo de cursos da mesma categoria na lista, quando há opções de outras categorias.
    public static final int MAXIMO_POR_CATEGORIA = 3;

    @Inject
    AcessoCursoService acessoCursoService;

    @Inject
    CursoRepository cursoRepository;

    @Inject
    InscricaoRepository inscricaoRepository;

    @Inject
    EmbeddingService embeddingService;

    @Inject
    RecomendacaoFallbackService fallbackService;

    public List<RecomendacaoResponse> recomendar(int limite) {
        Usuario usuario = acessoCursoService.usuarioAutenticado();
        String usuarioId = usuario.id.toString();

        Set<String> idsInscritos = inscricaoRepository.list("usuarioId", usuarioId).stream()
                .map(inscricao -> inscricao.cursoId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<Curso> candidatos = cursoRepository.findPublished().list().stream()
                .filter(curso -> curso.id != null)
                .filter(curso -> !idsInscritos.contains(curso.id.toString()))
                .filter(curso -> !usuarioId.equals(curso.autorId))
                .toList();
        if (candidatos.isEmpty()) {
            return List.of();
        }

        List<Curso> historico = cursosDoHistorico(idsInscritos);
        if (historico.isEmpty() || !embeddingService.disponivel()) {
            return fallbackService.recomendar(candidatos, limite);
        }

        try {
            return recomendarComIa(historico, candidatos, limite);
        } catch (RuntimeException e) {
            // A indisponibilidade da IA não pode derrubar a recomendação (seção 2.4.5).
            Log.warn("Falha na recomendação com IA; usando o fallback.", e);
            return fallbackService.recomendar(candidatos, limite);
        }
    }

    private List<RecomendacaoResponse> recomendarComIa(List<Curso> historico, List<Curso> candidatos, int limite) {
        Map<String, float[]> vetoresDoHistorico = new HashMap<>();
        for (Curso curso : historico) {
            vetoresDoHistorico.put(curso.id.toString(), embeddingService.embeddingDoCurso(curso));
        }
        float[] perfil = EmbeddingService.media(new ArrayList<>(vetoresDoHistorico.values()));
        Set<String> categoriasDoHistorico = historico.stream()
                .map(curso -> normalizar(curso.categoria))
                .filter(categoria -> !categoria.isEmpty())
                .collect(Collectors.toSet());

        List<Pontuado> ordenados = candidatos.stream()
                .map(curso -> {
                    float[] vetor = embeddingService.embeddingDoCurso(curso);
                    Curso maisParecido = historico.stream()
                            .max(Comparator.comparingDouble(feito -> EmbeddingService.similaridade(
                                    vetor, vetoresDoHistorico.get(feito.id.toString()))))
                            .orElse(null);
                    return new Pontuado(curso, EmbeddingService.similaridade(vetor, perfil), maisParecido);
                })
                .sorted(Comparator.comparingDouble(Pontuado::pontuacao).reversed())
                .toList();

        return diversificar(ordenados, limite).stream()
                .map(item -> new RecomendacaoResponse(
                        item.curso().id.toString(),
                        item.curso().titulo,
                        item.curso().categoria,
                        motivo(item, categoriasDoHistorico),
                        RecomendacaoResponse.ORIGEM_IA))
                .toList();
    }

    private record Pontuado(Curso curso, double pontuacao, Curso maisParecido) {
    }

    // Segue a ordem de pontuação, mas adia cursos de uma categoria que já apareceu MAXIMO_POR_CATEGORIA vezes.
    // Se não houver cursos de outras categorias, os adiados completam a lista.
    public static <T> List<T> diversificar(List<T> ordenados, int limite, Function<T, String> categoria) {
        List<T> escolhidos = new ArrayList<>();
        List<T> adiados = new ArrayList<>();
        Map<String, Integer> porCategoria = new HashMap<>();
        for (T item : ordenados) {
            if (escolhidos.size() == limite) {
                break;
            }
            String chave = categoria.apply(item);
            int quantidade = porCategoria.getOrDefault(chave, 0);
            if (quantidade < MAXIMO_POR_CATEGORIA) {
                escolhidos.add(item);
                porCategoria.put(chave, quantidade + 1);
            } else {
                adiados.add(item);
            }
        }
        for (T item : adiados) {
            if (escolhidos.size() == limite) {
                break;
            }
            escolhidos.add(item);
        }
        return escolhidos;
    }

    private static List<Pontuado> diversificar(List<Pontuado> ordenados, int limite) {
        return diversificar(ordenados, limite, item -> normalizar(item.curso().categoria));
    }

    private static String motivo(Pontuado item, Set<String> categoriasDoHistorico) {
        String categoria = item.curso().categoria;
        if (categoria != null && categoriasDoHistorico.contains(normalizar(categoria))) {
            return "Porque você está aprendendo sobre " + categoria.trim() + ".";
        }
        if (item.maisParecido() != null && item.maisParecido().titulo != null) {
            return "Relacionado ao curso \"" + item.maisParecido().titulo + "\", que você já começou.";
        }
        return "Recomendado com base nos cursos que você já realizou.";
    }

    private List<Curso> cursosDoHistorico(Set<String> idsInscritos) {
        List<ObjectId> ids = idsInscritos.stream()
                .filter(ObjectId::isValid)
                .map(ObjectId::new)
                .toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return cursoRepository.list("_id in ?1", ids);
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase();
    }
}
