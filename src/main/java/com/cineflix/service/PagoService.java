package com.cineflix.service;

import com.cineflix.dto.ReservaDTO;
import com.cineflix.repository.PagoProcedureRepository;
import com.paypal.core.PayPalHttpClient;
import com.paypal.orders.AmountWithBreakdown;
import com.paypal.orders.OrderRequest;
import com.paypal.orders.OrdersCreateRequest;
import com.paypal.orders.PurchaseUnitRequest;

import org.springframework.stereotype.Service;
import com.paypal.orders.LinkDescription;
import com.paypal.orders.Order;
import com.paypal.orders.OrdersCaptureRequest;


import com.paypal.http.HttpResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PagoService {

    
    
    private final PagoProcedureRepository pagoProcedureRepository;


    private final PDFGenerator pdfGenerator;
    
    private final  PayPalHttpClient paypalClient;

    public PagoService(PagoProcedureRepository pagoProcedureRepository, PDFGenerator pdfGenerator, PayPalHttpClient paypalClient) {
        this.pagoProcedureRepository = pagoProcedureRepository;
        this.pdfGenerator = pdfGenerator;
        this.paypalClient = paypalClient;
    }

    // 👉 Crear orden de PayPal
    public String crearOrdenPayPal(ReservaDTO reserva) throws IOException {
        OrdersCreateRequest request = new OrdersCreateRequest();
        request.prefer("return=representation");
        request.requestBody(new OrderRequest()
                .checkoutPaymentIntent("CAPTURE")
                .purchaseUnits(List.of(
                        new PurchaseUnitRequest().amountWithBreakdown(
                                new AmountWithBreakdown()
                                        .currencyCode("USD")
                                        .value(reserva.getTotal().toString())
                        )
                ))
        );

        HttpResponse<Order> response = paypalClient.execute(request);

        return response.result().links().stream()
                .filter(link -> "approve".equals(link.rel()))
                .findFirst()
                .map(LinkDescription::href)
                .orElseThrow(() -> new RuntimeException("No se recibió approvalLink de PayPal"));
    }

    // 👉 Capturar orden de PayPal y continuar flujo normal
    public byte[] capturarOrdenPayPal(String orderId, ReservaDTO reserva, String nombre, String apellido, String correo) throws IOException {
        OrdersCaptureRequest request = new OrdersCaptureRequest(orderId);
        HttpResponse<Order> response = paypalClient.execute(request);

        if (!"COMPLETED".equals(response.result().status())) {
            throw new IOException("El pago en PayPal no se completó. Estado: " + response.result().status());
        }

        // Ahora sí: registrar en DB como ya hacías
        Integer idPago = pagoProcedureRepository.registrarPago(
                reserva.getTotal(),
                "PAYPAL",
                LocalDateTime.now()
        );

        reserva.setIdReserva(idPago);

        String asientosCSV = reserva.getAsientosSeleccionados().stream()
                .map(a -> String.valueOf(a.getId_asiento()))
                .reduce((a, b) -> a + "," + b)
                .orElse("");

        pagoProcedureRepository.registrarBoletos(
                reserva.getIdFuncion(),
                1,
                idPago,
                1,
                "confirmado",
                asientosCSV
        );

        return pdfGenerator.generarPDFReserva(reserva, nombre, apellido, correo, "PAYPAL", orderId);
    }
}

