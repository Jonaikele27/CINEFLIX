package com.cineflix.controller;

import com.cineflix.service.UsuarioService;
import com.cineflix.entity.Usuario;
import jakarta.servlet.http.HttpSession;

import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

   
    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // 👉 Vista de login
    @GetMapping("/login")
    public String mostrarLogin() {
        return "iniciarSesion";
    }

    // 👉 Procesa el formulario de login
// ...existing code...
@PostMapping("/iniciarSesion")
public String login(@RequestParam String correo,
                    @RequestParam String contrasena,
                    HttpSession session,
                    Model model) {




        
     Usuario usuario = usuarioService.autenticar(correo, contrasena);

    if (usuario == null || !"ADMIN".equalsIgnoreCase(usuario.getRol())) {
        model.addAttribute("error", "Solo los administradores pueden iniciar sesión aquí.");
        return "iniciarSesion"; 
    }

    // Crear Authentication para Spring Security
    var auth = new UsernamePasswordAuthenticationToken(
            usuario.getCorreo(),
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol())) // ROLE_ADMIN
    );
SecurityContextHolder.getContext().setAuthentication(auth);

// 2️⃣ Guardar contexto de seguridad en la sesión HTTP
   session.setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());

    session.setAttribute("usuarioId", usuario.getIdUsuario());
    session.setAttribute("usuarioNombre", usuario.getNombre());
    session.setAttribute("usuarioRol", usuario.getRol());
    return "redirect:/admin";
}

    // 👉 Cerrar sesión
    @GetMapping("/logoutLogin")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}