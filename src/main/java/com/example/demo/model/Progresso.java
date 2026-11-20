package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Progresso de um usuário em um curso (BE-12). Existe um documento por inscrição.
// O percentual e o status são recalculados a cada atualização a partir das aulas atuais do curso.
public class Progresso extends PanacheMongoEntity {

    public String usuarioId;
    public String cursoId;

    // Ids das aulas que o usuário marcou como concluídas (sem repetição).
    public List<String> aulasConcluidas = new ArrayList<>();

    // Última aula aberta, usada no "continuar de onde parei".
    public String ultimaAulaId;

    public int percentual;
    public StatusProgresso status = StatusProgresso.NAO_INICIADO;

    public Instant iniciadoEm;
    public Instant atualizadoEm;
    public Instant concluidoEm;

    public static Progresso novo(String usuarioId, String cursoId) {
        Progresso progresso = new Progresso();
        progresso.usuarioId = usuarioId;
        progresso.cursoId = cursoId;
        progresso.atualizadoEm = Instant.now();
        return progresso;
    }
}
