package com.example.demo.service;

import com.example.demo.dto.CursoSemelhanteResponse;
import com.example.demo.dto.VerificarSemelhantesRequest;
import com.example.demo.model.Curso;
import com.example.demo.model.StatusCurso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.bson.types.ObjectId;

@ApplicationScoped
public class SimilaridadeCursoService {

    private static final double LIMIAR = 0.30;
    private static final int LIMITE_RESULTADOS = 5;
    private static final Set<String> STOPWORDS = Set.of(
            "a", "ao", "aos", "aquela", "aquele", "as", "com", "como", "da", "das", "de",
            "do", "dos", "e", "em", "entre", "essa", "esse", "esta", "este", "eu", "mais",
            "mas", "na", "nas", "no", "nos", "o", "os", "ou", "para", "pela", "pelas",
            "pelo", "pelos", "por", "que", "se", "sem", "ser", "sua", "suas", "seu",
            "seus", "um", "uma", "umas", "uns");

    @Inject
    CursoRepository cursoRepository;

    public List<CursoSemelhanteResponse> buscarSemelhantes(VerificarSemelhantesRequest request) {
        if (request == null) {
            throw new BadRequestException("Informe os dados do curso para verificar semelhanças.");
        }
        validarCursoIdOpcional(request.cursoId());
        return buscarSemelhantes(request.titulo(), request.descricao(), request.categoria(), request.cursoId());
    }

    public List<CursoSemelhanteResponse> buscarSemelhantes(
            String titulo,
            String descricao,
            String categoria,
            String cursoId) {
        validarCursoIdOpcional(cursoId);
        Set<String> tituloAlvo = normalizar(titulo);
        Set<String> descricaoAlvo = normalizar(descricao);
        Set<String> categoriaAlvo = normalizar(categoria);
        if (tituloAlvo.isEmpty() && descricaoAlvo.isEmpty() && categoriaAlvo.isEmpty()) {
            return List.of();
        }

        return cursoRepository.findCandidatesForSimilarity()
                .list()
                .stream()
                .filter(Objects::nonNull)
                .filter(curso -> curso.id != null)
                .filter(curso -> cursoId == null || !curso.id.toString().equals(cursoId))
                .map(curso -> comparar(
                        curso, tituloAlvo, descricaoAlvo, categoriaAlvo))
                .filter(resultado -> resultado.scoreBruto() >= LIMIAR)
                .sorted(Comparator.comparingDouble(Comparacao::scoreBruto)
                        .reversed()
                        .thenComparing(
                                resultado -> resultado.curso().titulo,
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .limit(LIMITE_RESULTADOS)
                .map(this::resposta)
                .toList();
    }

    public List<CursoSemelhanteResponse> buscarSemelhantesPorCurso(String courseId) {
        if (courseId == null || !ObjectId.isValid(courseId)) {
            throw new BadRequestException("courseId deve ser um ObjectId válido.");
        }
        Curso curso = cursoRepository.findById(new ObjectId(courseId));
        if (curso == null) {
            throw new NotFoundException("Curso não encontrado.");
        }
        return buscarSemelhantes(curso.titulo, curso.descricao, curso.categoria, courseId);
    }

    private Comparacao comparar(
            Curso curso,
            Set<String> tituloAlvo,
            Set<String> descricaoAlvo,
            Set<String> categoriaAlvo) {
        double tituloScore = jaccard(tituloAlvo, normalizar(curso.titulo));
        double descricaoScore = jaccard(descricaoAlvo, normalizar(curso.descricao));
        double categoriaScore = jaccard(categoriaAlvo, normalizar(curso.categoria));
        double scoreBruto = 0.50 * tituloScore + 0.35 * descricaoScore + 0.15 * categoriaScore;

        List<String> criterios = new ArrayList<>();
        if (tituloScore > 0) {
            criterios.add("TITULO");
        }
        if (descricaoScore > 0) {
            criterios.add("DESCRICAO");
        }
        if (categoriaScore > 0) {
            criterios.add("ASSUNTO");
        }

        return new Comparacao(curso, scoreBruto, List.copyOf(criterios));
    }

    private CursoSemelhanteResponse resposta(Comparacao comparacao) {
        Curso curso = comparacao.curso();
        StatusCurso status = curso.status == null ? StatusCurso.RASCUNHO : curso.status.canonico();
        return new CursoSemelhanteResponse(
                curso.id.toString(),
                curso.titulo,
                curso.categoria,
                status.name(),
                curso.autorId,
                buscarNomeInstrutor(curso.autorId),
                limitarScore(comparacao.scoreBruto()),
                comparacao.criteriosEmComum());
    }

    private String buscarNomeInstrutor(String autorId) {
        if (autorId == null || !ObjectId.isValid(autorId)) {
            return null;
        }
        Usuario autor = Usuario.findById(new ObjectId(autorId));
        return autor == null ? null : autor.nome;
    }

    private double jaccard(Set<String> alvo, Set<String> existente) {
        if (alvo.isEmpty() || existente.isEmpty()) {
            return 0;
        }
        Set<String> intersecao = new HashSet<>(alvo);
        intersecao.retainAll(existente);
        Set<String> uniao = new HashSet<>(alvo);
        uniao.addAll(existente);
        return (double) intersecao.size() / uniao.size();
    }

    private Set<String> normalizar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Set.of();
        }
        String semAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
        return java.util.Arrays.stream(semAcentos.split("[^\\p{L}\\p{N}]+"))
                .filter(token -> !token.isBlank() && !STOPWORDS.contains(token))
                .collect(Collectors.toSet());
    }

    private double limitarScore(double score) {
        double limitado = Math.max(0, Math.min(1, score));
        return Math.round(limitado * 100.0) / 100.0;
    }

    private void validarCursoIdOpcional(String cursoId) {
        if (cursoId != null && !cursoId.isBlank() && !ObjectId.isValid(cursoId)) {
            throw new BadRequestException("cursoId deve ser um ObjectId válido.");
        }
    }

    private record Comparacao(Curso curso, double scoreBruto, List<String> criteriosEmComum) {
    }
}
