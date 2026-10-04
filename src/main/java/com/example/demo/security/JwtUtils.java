package com.example.demo.security;

import io.smallrye.jwt.build.Jwt;
import java.util.Set;

public class JwtUtils {

    public static String generateToken(String email, String role) {
        return Jwt.issuer("bbdemy-app")
                  .upn(email)
                  .groups(Set.of(role))
                  .sign();
    }
}
