package com.example.demo.service;

import com.example.demo.dto.FeedbackRecomendacaoDTO;
import com.example.demo.model.FeedbackRecomendacao;
import com.example.demo.model.Usuario;
import com.example.demo.repository.FeedbackRecomendacaoRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class FeedbackRecomendacaoService {

    @Inject
    FeedbackRecomendacaoRepository repository;

    public FeedbackRecomendacao registrar(
            Usuario usuario,
            FeedbackRecomendacaoDTO dto) {

        FeedbackRecomendacao feedback =
                new FeedbackRecomendacao();

        feedback.usuarioId =
                usuario.id.toString();

        feedback.cursoId =
                dto.cursoId();

        feedback.util =
                dto.util();

        repository.persist(feedback);

        return feedback;
    }
}
