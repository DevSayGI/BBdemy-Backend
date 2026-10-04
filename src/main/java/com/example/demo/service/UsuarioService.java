package com.example.demo.service;

import com.example.demo.model.Usuario;
import org.mindrot.jbcrypt.BCrypt;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class UsuarioService {

    public void registrarUsuario(Usuario usuario) {
        // Criptografa a senha antes de salvar
        usuario.passwordHash = BCrypt.hashpw(usuario.passwordHash, BCrypt.gensalt());
        usuario.persist();
    }

    public boolean verificarSenha(String senhaDigitada, String senhaHash) {
        return BCrypt.checkpw(senhaDigitada, senhaHash);
    }
}
