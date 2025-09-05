package com.cineflix.repository;

import com.cineflix.entity.Usuario;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Usuario findByCorreoAndContrasenaHash(String correo, String contrasenaHash);
    Optional<Usuario> findByCorreo(String correo);

}