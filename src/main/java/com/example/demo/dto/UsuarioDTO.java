package com.example.demo.dto;

import java.util.List;

public class UsuarioDTO {
    private String nome;
    private String email;
    private String matricula;
    private String senha;
    private int pontos;
    private String area;
    private List<String> interesses;
    private List<String> categoriasFavoritas;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public int getPontos() {
        return pontos;
    }

    public void setPontos(int pontos) {
        this.pontos = pontos;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public List<String> getInteresses() {
        return interesses;
    }

    public void setInteresses(List<String> interesses) {
        this.interesses = interesses;
    }

    public List<String> getCategoriasFavoritas() {
        return categoriasFavoritas;
    }

    public void setCategoriasFavoritas(
            List<String> categoriasFavoritas) {

        this.categoriasFavoritas = categoriasFavoritas;
    }
}
