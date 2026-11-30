package com.patitas.auth.application.service;

import com.patitas.auth.adapter.out.persistence.UsuarioJpaRepository;
import com.patitas.auth.application.dto.AuthResponse;
import com.patitas.auth.application.dto.LoginRequest;
import com.patitas.auth.application.dto.RegisterRequest;
import com.patitas.auth.domain.exception.CredencialesInvalidasException;
import com.patitas.auth.domain.model.Usuario;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioJpaRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UsuarioJpaRepository usuarioRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        Usuario usuario = new Usuario();
        usuario.setUsername(request.username());
        usuario.setPassword(passwordEncoder.encode(request.password()));
        usuario.setRol(request.rol());
        usuarioRepository.save(usuario);

        return new AuthResponse(jwtService.generateToken(usuario.getUsername(), usuario.getRol()));
    }

    public AuthResponse login(LoginRequest request) {
        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password());
        UserDetails usuario;
        try {
            usuario = (UserDetails) authenticationManager.authenticate(credentials).getPrincipal();
        } catch (BadCredentialsException e) {
            throw new CredencialesInvalidasException();
        }

        String rol = usuario.getAuthorities().iterator().next().getAuthority();
        return new AuthResponse(jwtService.generateToken(usuario.getUsername(), rol));
    }
}
