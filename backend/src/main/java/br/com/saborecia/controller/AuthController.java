package br.com.saborecia.controller;

import br.com.saborecia.dto.AuthDto.*;
import br.com.saborecia.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/login")
    public Sessao login(@Valid @RequestBody Login input) { return auth.login(input); }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Sessao register(@Valid @RequestBody Cadastro input) { return auth.cadastrar(input); }

    @PutMapping("/perfil")
    @PreAuthorize("isAuthenticated()")
    public Perfil atualizar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PerfilUpdate input) {
        return auth.atualizar(Long.parseLong(jwt.getSubject()), input);
    }
}
