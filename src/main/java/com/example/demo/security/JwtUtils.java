package com.example.demo.security;

import io.smallrye.jwt.build.Jwt;
import java.time.Duration;
import java.util.Set;

public class JwtUtils {

    public static final String ISSUER = "bbdemy-app";
    public static final long DURACAO_SEGUNDOS = Duration.ofHours(2).toSeconds();

    // Gera o JWT assinado com a chave privada (smallrye.jwt.sign.key.location)
    public static String generateToken(String email, String role) {
        return Jwt.issuer(ISSUER)
                  .upn(email)
                  .groups(Set.of(role))
                  .expiresIn(DURACAO_SEGUNDOS)
                  .sign();
    }
}
