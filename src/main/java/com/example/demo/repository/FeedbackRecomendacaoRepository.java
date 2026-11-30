package com.example.demo.repository;

import com.example.demo.model.FeedbackRecomendacao;

import io.quarkus.mongodb.panache.PanacheMongoRepository;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class FeedbackRecomendacaoRepository
        implements PanacheMongoRepository<FeedbackRecomendacao> {
}