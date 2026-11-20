package com.example.demo.ai;

import com.example.demo.dto.RecomendacaoResponse;
import com.example.demo.model.Curso;
import com.example.demo.repository.InscricaoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

// Recomendação sem IA (seções 2.4.3 e 2.4.5): usada quando o usuário ainda não tem histórico
// ou quando o modelo de embeddings não está disponível.
//
// Versão básica: cursos mais procurados (inscrições) e, no empate, os mais recentes.
// O BE-16 (fallback da recomendação) completa esta classe com a área do funcionário
// e as categorias de interesse informadas por ele.
@ApplicationScoped
public class RecomendacaoFallbackService {

    @Inject
    InscricaoRepository inscricaoRepository;

    public List<RecomendacaoResponse> recomendar(List<Curso> candidatos, int limite) {
        Map<String, Long> inscritosPorCurso = candidatos.stream()
                .collect(Collectors.toMap(
                        curso -> curso.id.toString(),
                        curso -> inscricaoRepository.contarPorCurso(curso.id.toString()),
                        (a, b) -> a));

        return candidatos.stream()
                .sorted(Comparator
                        .comparing((Curso curso) -> inscritosPorCurso.get(curso.id.toString()),
                                Comparator.reverseOrder())
                        .thenComparing(RecomendacaoFallbackService::dataDePublicacao,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limite)
                .map(curso -> new RecomendacaoResponse(
                        curso.id.toString(),
                        curso.titulo,
                        curso.categoria,
                        inscritosPorCurso.get(curso.id.toString()) > 0
                                ? "Um dos cursos mais procurados da plataforma."
                                : "Curso disponível recentemente na plataforma.",
                        RecomendacaoResponse.ORIGEM_FALLBACK))
                .toList();
    }

    private static Instant dataDePublicacao(Curso curso) {
        if (curso.historico != null) {
            Instant publicado = curso.historico.stream()
                    .filter(evento -> "APROVADO".equals(evento.tipo) || "PUBLICADO".equals(evento.tipo))
                    .map(evento -> evento.em)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .orElse(null);
            if (publicado != null) {
                return publicado;
            }
        }
        return curso.criadoEm;
    }
}
