package com.example.demo.dto;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.Curso;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// Aulas e materiais de um curso para quem tem acesso (BE-11).
// Diferente da página de detalhes (BE-6), aqui vai o urlMaterial de todos os conteúdos.
// O embedding fica de fora: é dado interno da IA.
public record ConteudoCursoResponse(
        String cursoId,
        String titulo,
        int totalAulas,
        int totalConteudos,
        List<AulaItem> aulas) {

    public static ConteudoCursoResponse from(Curso curso) {
        List<AulaItem> aulas = curso.aulas == null
                ? List.of()
                : curso.aulas.stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingInt(a -> a.ordem))
                        .map(AulaItem::from)
                        .toList();
        int totalConteudos = aulas.stream().mapToInt(a -> a.conteudos().size()).sum();
        return new ConteudoCursoResponse(
                curso.id.toString(),
                curso.titulo,
                aulas.size(),
                totalConteudos,
                aulas);
    }

    public record AulaItem(
            String id,
            String titulo,
            int ordem,
            List<ConteudoItem> conteudos) {

        static AulaItem from(Aula aula) {
            List<ConteudoItem> conteudos = aula.conteudos == null
                    ? List.of()
                    : aula.conteudos.stream()
                            .filter(Objects::nonNull)
                            .sorted(Comparator.comparingInt(c -> c.ordem))
                            .map(ConteudoItem::from)
                            .toList();
            return new AulaItem(
                    aula.id == null ? null : aula.id.toString(),
                    aula.titulo,
                    aula.ordem,
                    conteudos);
        }
    }

    public record ConteudoItem(
            String id,
            String titulo,
            Conteudo.Tipo tipo,
            int ordem,
            String urlMaterial,
            int duracaoSegundos,
            String resumo) {

        static ConteudoItem from(Conteudo conteudo) {
            return new ConteudoItem(
                    conteudo.id == null ? null : conteudo.id.toString(),
                    conteudo.titulo,
                    conteudo.tipo,
                    conteudo.ordem,
                    conteudo.urlMaterial,
                    conteudo.duracaoSegundos,
                    conteudo.resumo);
        }
    }
}
