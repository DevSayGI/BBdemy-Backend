package com.example.demo.repository;

import com.example.demo.model.Conteudo;
import io.quarkus.mongodb.panache.PanacheMongoRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ConteudoRepository implements PanacheMongoRepository<Conteudo> {
}
