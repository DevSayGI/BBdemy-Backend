package com.example.demo.dto;

// Item de GET /alunos/me/recomendacoes, no formato Recomendacao do front (aprendizado.models.ts):
// { id, titulo, categoria, motivo }. "origem" diz se veio da IA ("IA") ou do fallback ("FALLBACK"),
// para a tela poder mostrar o estado de fallback (FE-18).
public record RecomendacaoResponse(
        String id,
        String titulo,
        String categoria,
        String motivo,
        String origem,
        Boolean util) {

    public RecomendacaoResponse(
            String id,
            String titulo,
            String categoria,
            String motivo,
            String origem) {
        this(id, titulo, categoria, motivo, origem, null);
    }

    public static final String ORIGEM_IA = "IA";
    public static final String ORIGEM_FALLBACK = "FALLBACK";
}
