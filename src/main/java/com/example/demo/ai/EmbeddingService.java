package com.example.demo.ai;

import com.example.demo.model.Curso;
import dev.langchain4j.model.embedding.AllMiniLmL6V2QuantizedEmbeddingModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.eclipse.microprofile.config.inject.ConfigProperty;

// Geração de embeddings (vetores de significado) para a IA do BBdemy (seções 3.3 e 4.3 do documento).
// Usa o modelo all-MiniLM-L6-v2 do LangChain4j, que roda dentro do próprio backend:
// é gratuito, não precisa de chave de API nem de internet.
//
// É a peça compartilhada da IA: a recomendação (BE-15) e a identificação de cursos
// semelhantes (BE-18) devem usar este serviço, para o projeto ter um único modelo.
@ApplicationScoped
public class EmbeddingService {

    @ConfigProperty(name = "bbdemy.ia.habilitada", defaultValue = "true")
    boolean habilitada;

    private volatile EmbeddingModel modelo;
    private volatile boolean falhouAoCarregar;

    // Cache por curso: o vetor só é recalculado quando o texto do curso muda.
    private final Map<String, VetorEmCache> cacheDeCursos = new ConcurrentHashMap<>();

    private record VetorEmCache(int hashDoTexto, float[] vetor) {
    }

    // false quando a IA está desligada na configuração ou o modelo não carregou.
    // Quem usa este serviço deve ter um caminho alternativo (fallback, seção 2.4.5).
    public boolean disponivel() {
        return habilitada && carregarModelo() != null;
    }

    public float[] embedding(String texto) {
        EmbeddingModel atual = carregarModelo();
        if (!habilitada || atual == null) {
            throw new IllegalStateException("Serviço de IA indisponível.");
        }
        return atual.embed(texto == null ? "" : texto).content().vector();
    }

    // Vetor de um curso a partir do título, da categoria, da descrição e dos títulos das aulas.
    public float[] embeddingDoCurso(Curso curso) {
        String texto = textoDoCurso(curso);
        String chave = curso.id == null ? texto : curso.id.toString();
        VetorEmCache emCache = cacheDeCursos.get(chave);
        if (emCache != null && emCache.hashDoTexto() == texto.hashCode()) {
            return emCache.vetor();
        }
        float[] vetor = embedding(texto);
        cacheDeCursos.put(chave, new VetorEmCache(texto.hashCode(), vetor));
        return vetor;
    }

    public static String textoDoCurso(Curso curso) {
        String aulas = curso.aulas == null
                ? ""
                : curso.aulas.stream()
                        .filter(Objects::nonNull)
                        .map(aula -> aula.titulo)
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(". "));
        return Stream.of(curso.titulo, curso.categoria, curso.descricao, aulas)
                .filter(parte -> parte != null && !parte.isBlank())
                .collect(Collectors.joining(". "));
    }

    // Similaridade de cosseno: perto de 1 = assuntos parecidos; perto de 0 = sem relação.
    public static double similaridade(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length || a.length == 0) {
            return 0;
        }
        double produto = 0;
        double normaA = 0;
        double normaB = 0;
        for (int i = 0; i < a.length; i++) {
            produto += a[i] * b[i];
            normaA += a[i] * a[i];
            normaB += b[i] * b[i];
        }
        if (normaA == 0 || normaB == 0) {
            return 0;
        }
        return produto / (Math.sqrt(normaA) * Math.sqrt(normaB));
    }

    // Média de vários vetores, usada para representar o histórico do usuário num vetor só.
    public static float[] media(List<float[]> vetores) {
        if (vetores == null || vetores.isEmpty()) {
            return null;
        }
        float[] soma = new float[vetores.get(0).length];
        for (float[] vetor : vetores) {
            for (int i = 0; i < soma.length; i++) {
                soma[i] += vetor[i];
            }
        }
        for (int i = 0; i < soma.length; i++) {
            soma[i] /= vetores.size();
        }
        return soma;
    }

    // O modelo só é carregado no primeiro uso, para não atrasar a subida do backend.
    private EmbeddingModel carregarModelo() {
        if (modelo != null || falhouAoCarregar || !habilitada) {
            return modelo;
        }
        synchronized (this) {
            if (modelo == null && !falhouAoCarregar) {
                try {
                    modelo = new AllMiniLmL6V2QuantizedEmbeddingModel();
                } catch (RuntimeException | LinkageError e) {
                    falhouAoCarregar = true;
                    Log.warn("Não foi possível carregar o modelo de embeddings; usando o fallback.", e);
                }
            }
        }
        return modelo;
    }
}
