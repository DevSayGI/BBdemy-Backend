package com.example.demo.service;

import com.example.demo.model.Perfil;
import com.example.demo.model.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.mindrot.jbcrypt.BCrypt;

@ApplicationScoped
public class UsuarioService {

    public void registrarUsuario(Usuario usuario) {
        // Criptografa a senha antes de salvar
        usuario.passwordHash = BCrypt.hashpw(usuario.passwordHash, BCrypt.gensalt());
        usuario.persist();
    }

    public boolean verificarSenha(String senhaDigitada, String senhaHash) {
        try {
            return BCrypt.checkpw(senhaDigitada, senhaHash);
        } catch (IllegalArgumentException e) {
            return false; // hash salvo em formato inválido
        }
    }

    public Usuario buscarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return Usuario.find("email = ?1", email.trim().toLowerCase()).firstResult();
    }

    public Usuario buscarPorMatricula(String matricula) {
        if (matricula == null || matricula.isBlank()){
            return null;
        }

        return Usuario.find("matricula = ?1", matricula.trim()).firstResult();
    }

    public boolean emailExiste(String email) {
        return buscarPorEmail(email) != null;
    }

    public boolean matriculaExiste(String matricula){
        return buscarPorMatricula(matricula) != null;
    }

    public Usuario buscarPorLogin(String login){
        if (login == null || login.isBlank()){
            return null;
        }
        String identificador = login.trim();
        if(identificador.contains("@")){
            return buscarPorEmail(identificador);
        }
        return buscarPorMatricula(identificador);
    }

    // Todo cadastro novo nasce como ALUNO. Virar PROFESSOR/ADMIN é decisão de um admin.
    public Usuario cadastrar(String nome, String email, String senha, String matricula) {
        if (nome == null || nome.isBlank()
                || email == null || email.isBlank()
                || senha == null || senha.length() < 6) {
            throw new IllegalArgumentException("Informe nome, e-mail e uma senha de pelo menos 6 caracteres");
        }
        Usuario usuario = new Usuario();
        usuario.nome = nome.trim();
        usuario.email = email.trim().toLowerCase();

        //Matrícula opcional
        usuario.matricula = (matricula == null || matricula.isBlank()) ? null : matricula.trim().toUpperCase();

        usuario.passwordHash = senha; // registrarUsuario troca a senha pura pelo hash antes de salvar
        usuario.perfil = Perfil.ALUNO;
        usuario.pontos = 0;
        registrarUsuario(usuario);
        return usuario;
    }

    public Usuario alterarPerfil(String usuarioId, Perfil perfil) {
        if (perfil == null) {
            throw new BadRequestException("Informe um perfil válido.");
        }
        if (usuarioId == null || !ObjectId.isValid(usuarioId)) {
            throw new BadRequestException("O identificador do usuário é inválido.");
        }

        Usuario usuario = Usuario.findById(new ObjectId(usuarioId));
        if (usuario == null) {
            throw new NotFoundException("Usuário não encontrado.");
        }

        usuario.perfil = perfil;
        usuario.update();
        return usuario;
    }

    public Optional<Usuario> autenticar(String login, String senha) {
        Usuario usuario = buscarPorLogin(login);
        if (usuario == null || senha == null || usuario.passwordHash == null
                || !verificarSenha(senha, usuario.passwordHash)) {
            return Optional.empty();
        }
        return Optional.of(usuario);
    }
}
