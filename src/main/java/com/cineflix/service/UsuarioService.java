package com.cineflix.service;

import com.cineflix.entity.Usuario;
import com.cineflix.repository.UsuarioRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    // Password encoder - use BCrypt. If you have a global bean, prefer injecting it instead.
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();


    public Usuario registrarUsuario(String nombre, String correo, String contrasenaHash) {
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
    // Encode the plain password before saving. If the caller already provides a hash,
    // this will double-encode it, so prefer calling this method with the raw password.
    usuario.setContrasenaHash(passwordEncoder.encode(contrasenaHash));
    // store role without the ROLE_ prefix; Spring Security will add it when using .roles(...)
    usuario.setRol("ADMIN"); 
        return usuarioRepository.save(usuario);
    }

    public Usuario autenticar(String correo, String contrasena) {
        return usuarioRepository.findByCorreo(correo)
                .filter(u -> u.getContrasenaHash() != null && passwordEncoder.matches(contrasena, u.getContrasenaHash()))
                .orElse(null);
    }
  
@Override
public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
    Usuario usuario = usuarioRepository.findByCorreo(correo)
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

    // Ensure role passed to .roles(...) does not contain the ROLE_ prefix
    String rol = usuario.getRol();
    if (rol != null && rol.startsWith("ROLE_")) {
        rol = rol.substring(5);
    }

    return User.builder()
            .username(usuario.getCorreo())
            .password(usuario.getContrasenaHash())
            .roles(rol) // "ADMIN" o "USER"
            .build();
}



}