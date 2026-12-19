package com.dibladi.dibladibackend.service;

import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailService emailService;

    @BeforeEach
    void setUp() throws Exception {
        emailService = new EmailService(mailSender);
        ReflectionTestUtils.setField(emailService, "fromAddress", "no-reply@dibladi.com");
        ReflectionTestUtils.setField(emailService, "frontendUrl", "http://localhost:5173/");
        ReflectionTestUtils.setField(emailService, "supportEmail", "contact.dibladi@gmail.com");
        ReflectionTestUtils.setField(emailService, "logoUrl", "http://localhost:5173/logo-dibladi.png");
        ReflectionTestUtils.setField(emailService, "tokenValidityMinutes", 60L);
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
    }

    @Test
    void passwordResetEmailUsesConfiguredFrontendAndSharedProfessionalTemplate() throws Exception {
        emailService.sendPasswordResetEmail("client@example.com", "a+b/c?&");

        ArgumentCaptor<MimeMessage> messageCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        String html = findHtml(messageCaptor.getValue().getContent());

        assertTrue(html.contains("http://localhost:5173/reset-password?token=a%2Bb%2Fc%3F%26"));
        assertFalse(html.contains("http://localhost:5173//reset-password"));
        assertTrue(html.contains("alt=\"DiblaDi\""));
        assertTrue(html.contains("width=\"140\""));
        assertTrue(html.contains("src=\"http://localhost:5173/logo-dibladi.png\""));
        assertTrue(html.contains("Réinitialisez votre mot de passe DiblaDi. Ce lien est valable 60 minutes."));
        assertTrue(html.contains("Ce lien est valable 60 minutes et ne peut être utilisé qu'une seule fois."));
        assertTrue(html.contains("Ne transmettez jamais ce lien."));
        assertTrue(html.contains("mailto:contact.dibladi@gmail.com"));
    }

    private String findHtml(Object content) throws Exception {
        if (content instanceof String text) {
            return text;
        }
        if (content instanceof Multipart multipart) {
            for (int index = 0; index < multipart.getCount(); index++) {
                BodyPart bodyPart = multipart.getBodyPart(index);
                String html = findHtml(bodyPart.getContent());
                if (!html.isBlank()) {
                    return html;
                }
            }
        }
        return "";
    }
}
