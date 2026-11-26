package com.example.demo.dto;

import com.example.demo.model.Perfil;
import com.example.demo.model.Usuario;

import java.util.List;

public record UsuarioResponse(

        String id,

        String nome,

        String email,

        String matricula,

        Perfil perfil,

        Integer pontos,

        String area,

        List<String> interesses,

        List<String> categoriasFavoritas

) {

    public static UsuarioResponse de(Usuario u) {

        return new UsuarioResponse(
                u.id.toString(),
                u.nome,
                u.email,
                u.matricula,
                u.perfil,
                u.pontos,
                u.area,
                u.interesses,
                u.categoriasFavoritas);
    }

}