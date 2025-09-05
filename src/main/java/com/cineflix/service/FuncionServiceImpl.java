package com.cineflix.service;

import com.cineflix.dto.FuncionViewDTO;
import com.cineflix.entity.Funcion;
import com.cineflix.repository.FuncionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class FuncionServiceImpl implements FuncionService {


    private final FuncionRepository funcionRepository;

    private static final int TIEMPO_EXTRA_MIN = 30;

    public FuncionServiceImpl(FuncionRepository funcionRepository) {
        this.funcionRepository = funcionRepository;
    }


    @Override
    public List<FuncionViewDTO> obtenerFuncionesPorPelicula(int idPelicula) {
        List<Funcion> funciones = funcionRepository.findByPelicula_IdPelicula(idPelicula);

        DateTimeFormatter formatterFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter formatterHora = DateTimeFormatter.ofPattern("HH:mm");

        return funciones.stream().map(funcion -> {
            FuncionViewDTO dto = new FuncionViewDTO();
            dto.setIdFuncion(funcion.getIdFuncion());
            dto.setSala(funcion.getSala().getNombre());
            dto.setFormato(funcion.getFormato());
            dto.setIdioma(funcion.getIdioma());
            dto.setFecha(funcion.getFecha().format(formatterFecha));
            dto.setHora(funcion.getHora().format(formatterHora));
            return dto;
        }).toList();
    }

    @Override
    public Funcion obtenerPorId(Integer idFuncion) {
        return funcionRepository.findById(idFuncion)
                .orElseThrow(() -> new RuntimeException("Función no encontrada con ID: " + idFuncion));
    }

    public Funcion addFuncion(Funcion funcion) {
        return funcionRepository.save(funcion);
    }
// public List<String> calcularHorasDisponibles(Integer idSala, LocalDate fecha, int duracionNuevaPelicula) {

//     if(fecha.isBefore(LocalDate.now())) {
//         return new ArrayList<>();
//     }

//     List<Funcion> funciones = funcionRepository.findBySala_IdSalaAndFechaOrderByHoraAsc(idSala, fecha);
//     List<LocalTime> horariosDisponibles = new ArrayList<>();

//     LocalTime horaInicioDia = LocalTime.of(10, 0);
//     LocalTime horaCierreDia = LocalTime.of(23, 0);
//     int intervaloMinutos = 30;

//     // Determinar la hora mínima según la fecha
//     LocalTime horaMinima = horaInicioDia;
//     if (fecha.equals(LocalDate.now())) {
//         // Redondear la hora actual hacia el próximo bloque de 30 minutos
//         LocalTime ahora = LocalTime.now().plusMinutes(60); // +1h de margen
//         int minuto = ahora.getMinute();
//         int redondeo = (minuto % intervaloMinutos == 0) ? 0 : (intervaloMinutos - minuto % intervaloMinutos);
//         horaMinima = ahora.plusMinutes(redondeo).withSecond(0).withNano(0);
//         if (horaMinima.isBefore(horaInicioDia)) horaMinima = horaInicioDia;
//     }

//     // Puntero inicial
//     LocalTime t = horaMinima;

//     if (funciones.isEmpty()) {
//         while (!t.plusMinutes(duracionNuevaPelicula).isAfter(horaCierreDia)) {
//             horariosDisponibles.add(t);
//             t = t.plusMinutes(intervaloMinutos);
//         }
//     } else {
//         for (Funcion f : funciones) {
//             LocalTime inicioOcupado = f.getHora();
//             LocalTime finOcupado = f.getHora().plusMinutes(f.getPelicula().getDuracionMin() + TIEMPO_EXTRA_MIN);

//             // Agregar todos los horarios posibles antes de la función existente
//             while (!t.plusMinutes(duracionNuevaPelicula).isAfter(inicioOcupado)) {
//                 horariosDisponibles.add(t);
//                 t = t.plusMinutes(intervaloMinutos);
//             }

//             // Mover puntero al final de la función actual + tiempo extra y redondear al próximo bloque de 30 min
//             t = finOcupado;
//             int min = t.getMinute();
//             if (min % intervaloMinutos != 0) {
//                 t = t.plusMinutes(intervaloMinutos - (min % intervaloMinutos));
//             }
//         }

//         // Agregar horarios después de la última función
//         while (!t.plusMinutes(duracionNuevaPelicula).isAfter(horaCierreDia)) {
//             horariosDisponibles.add(t);
//             t = t.plusMinutes(intervaloMinutos);
//         }
//     }

//     DateTimeFormatter formatterHora = DateTimeFormatter.ofPattern("H:mm");
//     return horariosDisponibles.stream()
//             .map(hora -> hora.format(formatterHora))
//             .toList();
// }

public List<String> calcularHorasDisponibles(Integer idSala, LocalDate fecha, int duracionNuevaPelicula) {
    if (fecha.isBefore(LocalDate.now())) {
        return new ArrayList<>();
    }

    List<Funcion> funciones = funcionRepository.findBySala_IdSalaAndFechaOrderByHoraAsc(idSala, fecha);
    LocalTime horaMinima = calcularHoraMinima(fecha, LocalTime.of(10, 0));
    return generarHorariosDisponibles(funciones, horaMinima, duracionNuevaPelicula, LocalTime.of(23, 0), 30)
            .stream()
            .map(hora -> hora.format(DateTimeFormatter.ofPattern("H:mm")))
            .toList();
}

// Calcula la hora mínima según la fecha y la hora de apertura
private LocalTime calcularHoraMinima(LocalDate fecha, LocalTime horaInicioDia) {
    if (!fecha.equals(LocalDate.now())) {
        return horaInicioDia;
    }

    LocalTime ahora = LocalTime.now().plusMinutes(60); // margen de 1 hora
    int intervalo = 30;
    int min = ahora.getMinute();
    int redondeo = (min % intervalo == 0) ? 0 : (intervalo - min % intervalo);
    LocalTime horaMin = ahora.plusMinutes(redondeo).withSecond(0).withNano(0);

    return horaMin.isBefore(horaInicioDia) ? horaInicioDia : horaMin;
}

// Genera la lista de horarios disponibles considerando funciones existentes
private List<LocalTime> generarHorariosDisponibles(List<Funcion> funciones, LocalTime horaMinima, int duracionNuevaPelicula, LocalTime horaCierreDia, int intervaloMinutos) {
    List<LocalTime> horarios = new ArrayList<>();
    LocalTime t = horaMinima;

    if (funciones.isEmpty()) {
        while (!t.plusMinutes(duracionNuevaPelicula).isAfter(horaCierreDia)) {
            horarios.add(t);
            t = t.plusMinutes(intervaloMinutos);
        }
        return horarios;
    }

    for (Funcion f : funciones) {
        LocalTime inicioOcupado = f.getHora();
        LocalTime finOcupado = f.getHora().plusMinutes((long)f.getPelicula().getDuracionMin() + TIEMPO_EXTRA_MIN);

        while (!t.plusMinutes(duracionNuevaPelicula).isAfter(inicioOcupado)) {
            horarios.add(t);
            t = t.plusMinutes(intervaloMinutos);
        }

        t = redondearAlProximoBloque(finOcupado, intervaloMinutos);
    }

    while (!t.plusMinutes(duracionNuevaPelicula).isAfter(horaCierreDia)) {
        horarios.add(t);
        t = t.plusMinutes(intervaloMinutos);
    }

    return horarios;
}

// Redondea un LocalTime al próximo múltiplo de intervalo
private LocalTime redondearAlProximoBloque(LocalTime tiempo, int intervaloMinutos) {
    int min = tiempo.getMinute();
    if (min % intervaloMinutos != 0) {
        tiempo = tiempo.plusMinutes((long)intervaloMinutos - (min % intervaloMinutos));
    }
    return tiempo;
}



}
