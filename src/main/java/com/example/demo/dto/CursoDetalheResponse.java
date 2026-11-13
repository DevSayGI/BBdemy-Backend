package com.example.demo.dto;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.StatusCurso;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// Dados da página de detalhes do curso (BE-6), no formato que o FE-7 consome.
// Expõe só o link do vídeo de cada aula; urlMaterial e embedding dos conteúdos ficam de fora.
public record CursoDetalheResponse(
        String id,
        String titulo,
        String descricao,
        String categoria,
        StatusCurso status,
        Double avaliacaoMedia,
        String autorId,
        String instrutor,
        Autor autor,
        int totalAulas,
        int totalConteudos,
        int duracaoTotalSegundos,
        List<AulaItem> aulas) {

    public record Autor(String id, String nome) {
    }

    public record AulaItem(
            String id,
            String titulo,
            int ordem,
            Conteudo.Tipo tipo,
            String videoUrl,
            Integer duracaoMin,
            int duracaoSegundos,
            List<ConteudoItem> conteudos) {

        public static AulaItem from(Aula aula) {
            List<Conteudo> ordenados = aula.conteudos == null
                    ? List.of()
                    : aula.conteudos.stream()
                            .filter(Objects::nonNull)
                            .sorted(Comparator.comparingInt(c -> c.ordem))
                            .toList();

            // O vídeo pode não ser o primeiro conteúdo da aula.
            Conteudo video = ordenados.stream()
                    .filter(c -> c.tipo == Conteudo.Tipo.VIDEO)
                    .findFirst()
                    .orElse(null);
            int duracaoSegundos = ordenados.stream().mapToInt(c -> c.duracaoSegundos).sum();

            return new AulaItem(
                    aula.id == null ? null : aula.id.toString(),
                    aula.titulo,
                    aula.ordem,
                    video == null ? Conteudo.Tipo.TEXTO : Conteudo.Tipo.VIDEO,
                    video == null ? null : video.urlMaterial,
                    duracaoSegundos == 0 ? null : (duracaoSegundos + 59) / 60,
                    duracaoSegundos,
                    ordenados.stream().map(ConteudoItem::from).toList());
        }
    }

    public record ConteudoItem(
            String id,
            String titulo,
            Conteudo.Tipo tipo,
            int ordem,
            int duracaoSegundos,
            String resumo) {

        public static ConteudoItem from(Conteudo conteudo) {
            return new ConteudoItem(
                    conteudo.id == null ? null : conteudo.id.toString(),
                    conteudo.titulo,
                    conteudo.tipo,
                    conteudo.ordem,
                    conteudo.duracaoSegundos,
                    conteudo.resumo);
        }
    }
}
