package com.example.demo.model;

import io.quarkus.mongodb.panache.PanacheMongoEntity;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class Curso extends PanacheMongoEntity {
    public String titulo;
    public String descricao;
    public String autorId;
    public List<Aula> aulas = new ArrayList<>();
    public List<MaterialCurso> materiais = new ArrayList<>();
    public String categoria;
    public Double avaliacaoMedia;
    public Long visualizacoes = 0L;
    public Integer pontuacaoTotal = 0;
    public StatusCurso status = StatusCurso.RASCUNHO;
    public Instant criadoEm = Instant.now();
    public Instant enviadoEm;
    public String motivoRejeicao;
    public List<EventoHistorico> historico = new ArrayList<>();

    public void registrarEvento(String tipo, Instant em, String por, String motivo) {
        if (historico == null) {
            historico = new ArrayList<>();
        }
        historico.add(new EventoHistorico(tipo, em, por, motivo));
    }

    public static class EventoHistorico {
        public String tipo;
        public Instant em;
        public String por;
        public String motivo;

        public EventoHistorico() {
        }

        public EventoHistorico(String tipo, Instant em, String por, String motivo) {
            this.tipo = tipo;
            this.em = em;
            this.por = por;
            this.motivo = motivo;
        }
    }
}
