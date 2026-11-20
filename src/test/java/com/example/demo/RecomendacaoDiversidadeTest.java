package com.example.demo;

import com.example.demo.ai.EmbeddingService;
import com.example.demo.ai.RecomendacaoService;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// Regras puras da recomendação (BE-15), sem banco e sem modelo de IA.
class RecomendacaoDiversidadeTest {

    private record Item(String nome, String categoria) {
    }

    @Test
    void naoDeixaUmaCategoriaDominarAsCincoPrimeiras() {
        // Seção 2.4.1: com cursos de outras categorias disponíveis, o top 5 não pode ser de uma categoria só.
        List<Item> ordenados = List.of(
                new Item("a1", "A"), new Item("a2", "A"), new Item("a3", "A"),
                new Item("a4", "A"), new Item("a5", "A"), new Item("b1", "B"));

        List<Item> escolhidos = RecomendacaoService.diversificar(ordenados, 5, Item::categoria);

        Assertions.assertEquals(List.of("a1", "a2", "a3", "b1", "a4"),
                escolhidos.stream().map(Item::nome).toList());
    }

    @Test
    void completaComAMesmaCategoriaQuandoNaoHaOutras() {
        List<Item> ordenados = List.of(
                new Item("a1", "A"), new Item("a2", "A"), new Item("a3", "A"), new Item("a4", "A"));

        List<Item> escolhidos = RecomendacaoService.diversificar(ordenados, 5, Item::categoria);

        Assertions.assertEquals(4, escolhidos.size());
    }

    @Test
    void respeitaOLimite() {
        List<Item> ordenados = List.of(new Item("a", "A"), new Item("b", "B"), new Item("c", "C"));

        Assertions.assertEquals(2, RecomendacaoService.diversificar(ordenados, 2, Item::categoria).size());
    }

    @Test
    void similaridadeDeCosseno() {
        float[] a = {1, 0};
        Assertions.assertEquals(1.0, EmbeddingService.similaridade(a, new float[] {2, 0}), 1e-9);
        Assertions.assertEquals(0.0, EmbeddingService.similaridade(a, new float[] {0, 3}), 1e-9);
        Assertions.assertEquals(0.0, EmbeddingService.similaridade(a, new float[] {0, 0}), 1e-9);
        Assertions.assertArrayEquals(new float[] {1, 1},
                EmbeddingService.media(List.of(new float[] {2, 0}, new float[] {0, 2})), 1e-6f);
    }
}
