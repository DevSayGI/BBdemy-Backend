package com.example.demo.service;

import com.example.demo.model.Curso;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CursoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class PontuacaoService {

    @Inject
    CursoRepository cursoRepository;

    public int calcularPontos(int nota) {
        return 10 * nota;
    }

    public void adicionarPontos(Curso curso, Usuario criador, int pontos) {
        curso.pontuacaoTotal = (curso.pontuacaoTotal == null ? 0 : curso.pontuacaoTotal) + pontos;
        criador.pontos = (criador.pontos == null ? 0 : criador.pontos) + pontos;
        cursoRepository.update(curso);
        criador.update();
    }
}
