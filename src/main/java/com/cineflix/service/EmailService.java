package com.cineflix.service;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    public void enviarCorreoConPDF(String destinatario, String asunto, byte[] pdfAdjunto) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true);

            helper.setTo(destinatario);
            helper.setSubject(asunto);
            helper.setText("Gracias por tu compra en CineFlix. Adjuntamos tu comprobante en PDF.");

            // Adjuntamos el PDF
            helper.addAttachment("reserva.pdf", new ByteArrayResource(pdfAdjunto));

            mailSender.send(mensaje);
            System.out.println("Correo enviado a " + destinatario);
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error enviando correo a " + destinatario);
        }
    }
}
