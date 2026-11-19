package com.example.demo.dto;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.MaterialCurso;
import java.time.Instant;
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
        String status,
        Double avaliacaoMedia,
        String autorId,
        String instrutor,
        Autor autor,
        List<MaterialCurso> materiais,
        boolean iniciado,
        int totalAulas,
        int totalConteudos,
        int duracaoTotalSegundos,
        List<AulaItem> aulas,
        Instant enviadoEm,
        List<HistoricoItem> historico) {

    public record Autor(String id, String nome) {
    }

    public record HistoricoItem(String tipo, Instant em, String por, String motivo) {
    }

    public record AulaItem(
            String id,
            String titulo,
            int ordem,
            String tipo,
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
            String tipo = aula.tipo != null
                    ? aula.tipo
                    : video == null ? Conteudo.Tipo.TEXTO.name() : Conteudo.Tipo.VIDEO.name();
            String videoUrl = aula.videoUrl != null ? aula.videoUrl : video == null ? null : video.urlMaterial;
            Integer duracaoMin = aula.duracaoMin != null
                    ? aula.duracaoMin
                    : duracaoSegundos == 0 ? null : (duracaoSegundos + 59) / 60;

            return new AulaItem(
                    aula.id == null ? null : aula.id.toString(),
                    aula.titulo,
                    aula.ordem,
                    tipo,
                    videoUrl,
                    duracaoMin,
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
