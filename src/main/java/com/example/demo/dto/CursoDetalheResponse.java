package com.example.demo.dto;

import com.example.demo.model.Aula;
import com.example.demo.model.Conteudo;
import com.example.demo.model.StatusCurso;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

// Dados da página de detalhes do curso (BE-6) e da sala de aula (BE-11), no formato que o front consome.
// Cada aula expõe o link do vídeo; os demais conteúdos com link viram "materiais".
// O embedding dos conteúdos nunca é exposto.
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
        int totalAulas,
        int totalConteudos,
        int duracaoTotalSegundos,
        List<AulaItem> aulas,
        List<MaterialItem> materiais,
        boolean iniciado) {

    public record Autor(String id, String nome) {
    }

    // O front só abre a página do curso e a sala de aula quando status = "PUBLICADO",
    // então o detalhe usa os mesmos nomes que a curadoria já devolve (CursoResponse).
    public static String statusParaFront(StatusCurso status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case PENDENTE -> "EM_REVISAO";
            case APROVADO -> "PUBLICADO";
            case REJEITADO -> "REJEITADO";
        };
    }

    // Material de apoio no formato do front: { id, nome, tipo, url, aulaId }.
    // A url só é preenchida para quem tem acesso aos conteúdos do curso (BE-11).
    public record MaterialItem(String id, String nome, String tipo, String url, String aulaId) {

        // Todo conteúdo com link que não é o vídeo principal da aula vira material.
        public static List<MaterialItem> listar(List<Aula> aulas, boolean comUrl) {
            List<MaterialItem> materiais = new ArrayList<>();
            if (aulas == null) {
                return materiais;
            }
            aulas.stream()
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparingInt(a -> a.ordem))
                    .forEach(aula -> {
                        List<Conteudo> ordenados = AulaItem.ordenar(aula);
                        Conteudo video = AulaItem.videoPrincipal(ordenados);
                        ordenados.stream()
                                .filter(c -> c != video)
                                .filter(c -> c.urlMaterial != null && !c.urlMaterial.isBlank())
                                .map(c -> new MaterialItem(
                                        c.id == null ? null : c.id.toString(),
                                        c.titulo,
                                        tipoPelaUrl(c.urlMaterial),
                                        comUrl ? c.urlMaterial : null,
                                        aula.id == null ? null : aula.id.toString()))
                                .forEach(materiais::add);
                    });
            return materiais;
        }

        // O front aceita PDF, PLANILHA, APRESENTACAO e LINK; o tipo sai da extensão do arquivo.
        static String tipoPelaUrl(String url) {
            String caminho = url.toLowerCase(Locale.ROOT).split("[?#]", 2)[0];
            if (caminho.endsWith(".pdf")) {
                return "PDF";
            }
            if (caminho.endsWith(".xls") || caminho.endsWith(".xlsx") || caminho.endsWith(".csv")) {
                return "PLANILHA";
            }
            if (caminho.endsWith(".ppt") || caminho.endsWith(".pptx")) {
                return "APRESENTACAO";
            }
            return "LINK";
        }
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
