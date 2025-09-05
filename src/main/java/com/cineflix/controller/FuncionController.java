package com.cineflix.controller;

import com.cineflix.entity.Funcion;
import com.cineflix.repository.FuncionRepository;
import com.cineflix.service.FuncionServiceImpl;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;


@RestController
@RequestMapping("/api/funciones")
public class FuncionController {

 
    private final FuncionRepository funcionRepository;

    private final FuncionServiceImpl funcionService;

    public FuncionController(FuncionRepository funcionRepository, FuncionServiceImpl funcionService) {
        this.funcionRepository = funcionRepository;
        this.funcionService = funcionService;
    }


    @GetMapping
    public List<Funcion> listarFunciones() {
        return funcionRepository.findAll();
    }

    @PostMapping
    public Funcion guardarFuncion(@RequestBody Funcion funcion) {
        return funcionRepository.save(funcion);
    }

@GetMapping("/horarios-disponibles")
public List<String> obtenerHorariosDisponibles(
        @RequestParam int idSala,
        @RequestParam String fecha,      // "yyyy-MM-dd"
        @RequestParam int duracionMin) {

    LocalDate localDate = LocalDate.parse(fecha);
    return funcionService.calcularHorasDisponibles(idSala, localDate, duracionMin);
}

}
