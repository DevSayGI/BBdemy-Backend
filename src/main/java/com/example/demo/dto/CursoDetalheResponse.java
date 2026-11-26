package com.example.demo.dto;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.MaterialCurso;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

// Dados da página de detalhes do curso (BE-6) e da sala de aula (BE-11), no formato que o front consome.
// Cada aula expõe o link do vídeo; o embedding dos conteúdos nunca é exposto.
// "iniciado" e o link dos materiais dependem do usuário autenticado (BE-11).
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
        List<HistoricoItem> historico,
        List<CursoSemelhanteResponse> cursosSemelhantes,
        Long visualizacoes,
        Integer pontuacaoTotal) {

    public CursoDetalheResponse(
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
            List<HistoricoItem> historico,
            List<CursoSemelhanteResponse> cursosSemelhantes) {
        this(
                id,
                titulo,
                descricao,
                categoria,
                status,
                avaliacaoMedia,
                autorId,
                instrutor,
                autor,
                materiais,
                iniciado,
                totalAulas,
                totalConteudos,
                duracaoTotalSegundos,
                aulas,
                enviadoEm,
                historico,
                cursosSemelhantes,
                0L,
                0);
    }

    public CursoDetalheResponse(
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
        this(
                id,
                titulo,
                descricao,
                categoria,
                status,
                avaliacaoMedia,
                autorId,
                instrutor,
                autor,
                materiais,
                iniciado,
                totalAulas,
                totalConteudos,
                duracaoTotalSegundos,
                aulas,
                enviadoEm,
                historico,
                List.of(),
                0L,
                0);
    }

    public CursoDetalheResponse {
        cursosSemelhantes = cursosSemelhantes == null ? List.of() : List.copyOf(cursosSemelhantes);
        visualizacoes = visualizacoes == null ? 0L : visualizacoes;
        pontuacaoTotal = pontuacaoTotal == null ? 0 : pontuacaoTotal;
    }

    public CursoDetalheResponse comCursosSemelhantes(List<CursoSemelhanteResponse> semelhantes) {
        return new CursoDetalheResponse(
                id,
                titulo,
                descricao,
                categoria,
                status,
                avaliacaoMedia,
                autorId,
                instrutor,
                autor,
                materiais,
                iniciado,
                totalAulas,
                totalConteudos,
                duracaoTotalSegundos,
                aulas,
                enviadoEm,
                historico,
                semelhantes,
                visualizacoes,
                pontuacaoTotal);
    }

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

        static List<Conteudo> ordenar(Aula aula) {
            return aula.conteudos == null
                    ? List.of()
                    : aula.conteudos.stream()
                            .filter(Objects::nonNull)
                            .sorted(Comparator.comparingInt(c -> c.ordem))
                            .toList();
        }

        // O vídeo pode não ser o primeiro conteúdo da aula.
        static Conteudo videoPrincipal(List<Conteudo> ordenados) {
            return ordenados.stream()
                    .filter(c -> c.tipo == Conteudo.Tipo.VIDEO)
                    .findFirst()
                    .orElse(null);
        }

        public static AulaItem from(Aula aula) {
            List<Conteudo> ordenados = ordenar(aula);
            Conteudo video = videoPrincipal(ordenados);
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
