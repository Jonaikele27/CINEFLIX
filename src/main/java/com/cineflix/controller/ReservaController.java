package com.cineflix.controller;

import java.util.*;
import java.util.stream.Collectors;
import java.math.BigDecimal;

import com.cineflix.dto.ReservaDTO;
import com.cineflix.entity.Asiento;
import com.cineflix.entity.Funcion;
import com.cineflix.entity.TipoPrecio;
import com.cineflix.service.AsientoFuncionService;
import com.cineflix.service.AsientoService;
import com.cineflix.service.EmailService;
import com.cineflix.service.FuncionService;
import com.cineflix.service.PagoService;
import com.cineflix.service.ReservaTemporalService;
import com.cineflix.service.TipoPrecioService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.support.SessionStatus;


@Controller
@RequestMapping("/reserva")
@SessionAttributes("reserva")
public class ReservaController {

     private FuncionService funcionService;
     private TipoPrecioService tipoPrecioService;
     private AsientoService asientoService;
     private AsientoFuncionService asientoFuncionService;
     private ReservaTemporalService reservaTemporalService;
     private PagoService pagoService;
     private EmailService emailService;
     private static final String TIPOS_PRECIO = "tiposPrecio";
     private static final String RUTA = "reserva/";
     private static final String REDIRECT_HOME = "redirect:/";
     private static final String PASO1 = "paso1"; 
     private static final String ERROR = "error";


     public ReservaController(FuncionService funcionService, TipoPrecioService tipoPrecioService,
                              AsientoService asientoService, AsientoFuncionService asientoFuncionService,
                              ReservaTemporalService reservaTemporalService, PagoService pagoService,
                              EmailService emailService) {
         this.funcionService = funcionService;
         this.tipoPrecioService = tipoPrecioService;
         this.asientoService = asientoService;
         this.asientoFuncionService = asientoFuncionService;
         this.reservaTemporalService = reservaTemporalService;
         this.pagoService = pagoService;
         this.emailService = emailService;
         
     }

    @GetMapping("/paso1/{idFuncion}")
    public String mostrarPaso1(@PathVariable Integer idFuncion, Model model) {
        Funcion funcion = funcionService.obtenerPorId(idFuncion);
        List<TipoPrecio> tiposPrecio = tipoPrecioService.obtenerTiposPorEdadYFormato(funcion.getFormato());

        ReservaDTO reserva = new ReservaDTO();
        reserva.setIdFuncion(funcion.getIdFuncion());
        reserva.setPelicula(funcion.getPelicula());
        reserva.setSala(funcion.getSala());
        reserva.setFecha(funcion.getFecha());
        reserva.setHora(funcion.getHora());
        reserva.setFormato(funcion.getFormato());

        model.addAttribute("reserva", reserva);
        model.addAttribute(TIPOS_PRECIO, tiposPrecio);
        return RUTA + PASO1;
    }

    @PostMapping("/paso1")
    public String procesarPaso1(@RequestParam Map<String, String> params,
                                 @ModelAttribute("reserva") ReservaDTO reserva,
                                 Model model) {

        Map<Integer, Integer> boletosSeleccionados = new HashMap<>();
        int totalBoletos = 0;
        BigDecimal totalFinal = BigDecimal.ZERO;

        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey().startsWith("boletos[")) {
                try {
                    Integer idTipoPrecio = Integer.parseInt(entry.getKey().replace("boletos[", "").replace("]", ""));
                    Integer cantidad = Integer.parseInt(entry.getValue());

                    if (cantidad > 0) {
                        boletosSeleccionados.put(idTipoPrecio, cantidad);
                        totalBoletos += cantidad;

                        TipoPrecio tipo = tipoPrecioService.obtenerPorId(idTipoPrecio);
                        BigDecimal precioUnitario = tipo.getPrecio().add(BigDecimal.valueOf(450));
                        totalFinal = totalFinal.add(precioUnitario.multiply(BigDecimal.valueOf(cantidad)));
                    }
                } catch (NumberFormatException ex) {
                    // ignorar
                }
            }
        }

        if (totalBoletos == 0) {
            model.addAttribute(ERROR, "Debes seleccionar al menos un boleto.");
            model.addAttribute(TIPOS_PRECIO, tipoPrecioService.obtenerTiposPorEdadYFormato(reserva.getFormato()));
            return RUTA + PASO1;
        }

        if (totalBoletos > 10) {
            model.addAttribute(ERROR, "No puedes seleccionar más de 10 boletos por transacción.");
            model.addAttribute(TIPOS_PRECIO, tipoPrecioService.obtenerTiposPorEdadYFormato(reserva.getFormato()));
            return RUTA + PASO1;
        }

        reserva.setBoletosSeleccionados(boletosSeleccionados);
        reserva.setTotal(totalFinal);
        return "redirect:/reserva/paso2";
    }

    @GetMapping("/paso2")
    public String mostrarPaso2(@ModelAttribute("reserva") ReservaDTO reserva, Model model) {
        if (reserva == null || reserva.getBoletosSeleccionados() == null || reserva.getBoletosSeleccionados().isEmpty()) {
            return REDIRECT_HOME;
        }

        reservaTemporalService.liberarAsientosExpirados(); // 🔧 Limpieza automática

        List<Asiento> asientosSala = asientoService.obtenerAsientosPorSala(reserva.getSala());
        asientosSala.sort(Comparator.comparing(Asiento::getFila).thenComparing(Asiento::getColumna));

        List<Asiento> asientosOcupados = asientoFuncionService.obtenerAsientosOcupadosPorFuncion(reserva.getIdFuncion());
        List<Integer> asientosBloqueados = reservaTemporalService.obtenerIdsAsientosBloqueadosTemporalmente(reserva.getIdFuncion());

        int totalBoletos = reserva.getBoletosSeleccionados().values().stream().mapToInt(Integer::intValue).sum();

            // Agrupar asientos por fila (A, B, C…)
       Map<String, List<Asiento>> asientosPorFila = asientosSala.stream()
            .collect(Collectors.groupingBy(a -> String.valueOf(a.getFila()), TreeMap::new, Collectors.toList()));

       model.addAttribute("asientosPorFila", asientosPorFila);
        model.addAttribute("ocupados", asientosOcupados.stream().map(Asiento::getId_asiento).toList());
        model.addAttribute("bloqueados", asientosBloqueados);
        model.addAttribute("totalBoletos", totalBoletos);

        return "reserva/paso2";
    }

    @PostMapping("/paso2")
    public String procesarPaso2(@RequestParam("asientos") List<Integer> idsAsientosSeleccionados,
                                @ModelAttribute("reserva") ReservaDTO reserva,
                                Model model) {
        if (reserva == null || reserva.getBoletosSeleccionados() == null) {
            return REDIRECT_HOME;
        }

        int totalBoletos = reserva.getBoletosSeleccionados().values().stream().mapToInt(Integer::intValue).sum();

        if (idsAsientosSeleccionados.size() != totalBoletos) {
            model.addAttribute(ERROR, "Debes seleccionar exactamente " + totalBoletos + " asientos.");
            List<Asiento> asientosSala = asientoService.obtenerAsientosPorSala(reserva.getSala());
            asientosSala.sort(Comparator.comparing(Asiento::getFila).thenComparing(Asiento::getColumna));
            model.addAttribute("asientos", asientosSala);
            model.addAttribute("ocupados", asientoFuncionService
                    .obtenerAsientosOcupadosPorFuncion(reserva.getIdFuncion())
                    .stream().map(Asiento::getId_asiento).toList());
            model.addAttribute("totalBoletos", totalBoletos);
            return "reserva/paso2";
        }

        List<Asiento> seleccionados = idsAsientosSeleccionados.stream()
                .map(id -> asientoService.obtenerPorId(id))
                .toList();

        reserva.setAsientosSeleccionados(seleccionados);

        String asientosCSV = seleccionados.stream()
                .map(a -> String.valueOf(a.getId_asiento()))
                .reduce((a, b) -> a + "," + b)
                .orElse("");
        reservaTemporalService.bloquearAsientosTemporal(reserva.getIdFuncion(), asientosCSV);

        return "redirect:/reserva/paso3";
    }

    @GetMapping("/paso3")
    public String mostrarPaso3(@ModelAttribute("reserva") ReservaDTO reserva, Model model) {
        if (reserva == null || reserva.getAsientosSeleccionados() == null || reserva.getAsientosSeleccionados().isEmpty()) {
            return REDIRECT_HOME;
        }

        reservaTemporalService.liberarAsientosExpirados(); // 🔧 Limpieza automática

        model.addAttribute("reserva", reserva);
        return "reserva/paso3";
    }

    @PostMapping("/confirmar")
    public ResponseEntity<byte[]> confirmarReserva(
            @SessionAttribute(value = "reserva", required = false) ReservaDTO reserva,
            @RequestParam String nombre,
            @RequestParam String apellido,
            @RequestParam String correo,
            @RequestParam String orderId,
            SessionStatus sessionStatus) {

// reserva == null || 
        if (reserva.getAsientosSeleccionados() == null || reserva.getAsientosSeleccionados().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        try {
           

            byte[] pdf = pagoService.capturarOrdenPayPal(orderId, reserva, nombre, apellido, correo);

            String asientosCSV = reserva.getAsientosSeleccionados().stream()
                    .map(a -> String.valueOf(a.getId_asiento()))
                    .reduce((a, b) -> a + "," + b)
                    .orElse("");

            asientoFuncionService.ocuparAsientos(reserva.getIdFuncion(), asientosCSV);
            reservaTemporalService.liberarAsientosReservados(reserva.getIdFuncion(), asientosCSV);

             // Enviar correo con PDF
        emailService.enviarCorreoConPDF(correo, "Comprobante de tu reserva CineFlix", pdf);
  

            sessionStatus.setComplete();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=confirmacion_reserva.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (Exception e) {

            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/cancelar")
    public ResponseEntity<Void> cancelarReserva(
            @SessionAttribute(value = "reserva", required = false) ReservaDTO reserva,
            SessionStatus sessionStatus) {

        if (reserva != null && reserva.getAsientosSeleccionados() != null && !reserva.getAsientosSeleccionados().isEmpty()) {
            String asientosCSV = reserva.getAsientosSeleccionados().stream()
                    .map(a -> String.valueOf(a.getId_asiento()))
                    .reduce((a, b) -> a + "," + b)
                    .orElse("");

            reservaTemporalService.liberarAsientosReservados(reserva.getIdFuncion(), asientosCSV);
        }

        sessionStatus.setComplete();
        return ResponseEntity.ok().build();
    }



    @PostMapping("/liberar-temporal")
        public ResponseEntity<Void> liberarAsientosTemporalDesdeFrontend(
                @RequestParam("idFuncion") Integer idFuncion,
                @RequestParam("asientos") String asientosCSV) {

            reservaTemporalService.liberarAsientosReservados(idFuncion, asientosCSV);
            return ResponseEntity.ok().build();
        }

}
