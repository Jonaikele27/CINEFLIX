package com.cineflix.service;

import com.paypal.orders.*;
import com.paypal.http.HttpResponse;
import com.paypal.core.PayPalHttpClient;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class PaymentService {

    private final PayPalHttpClient paypalClient;

    public PaymentService(PayPalHttpClient paypalClient) {
        this.paypalClient = paypalClient;
    }

    // 👉 Crear una orden (ejemplo con un monto fijo de 10 USD)
    public HttpResponse<Order> createOrder() throws IOException {
        OrdersCreateRequest request = new OrdersCreateRequest();
        request.prefer("return=representation");
        request.requestBody(new OrderRequest()
            .checkoutPaymentIntent("CAPTURE")
            .purchaseUnits(List.of(
                new PurchaseUnitRequest().amountWithBreakdown(
                    new AmountWithBreakdown().currencyCode("USD").value("10.00")
                )
            ))
        );

        return paypalClient.execute(request);
    }

    // 👉 Capturar una orden
    public HttpResponse<Order> captureOrder(String orderId) throws IOException {
        OrdersCaptureRequest request = new OrdersCaptureRequest(orderId);
        request.requestBody(new OrderRequest());
        return paypalClient.execute(request);
    }
}
