package com.dibladi.dibladibackend.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Service d'envoi d'emails transactionnels DiblaDi.
 * Les envois sont @Async pour ne pas bloquer la réponse HTTP de l'admin.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.mail.support}")
    private String supportEmail;

    @Value("${app.mail.logo-url}")
    private String logoUrl;

    @Value("${app.password-reset.token-validity-minutes}")
    private long tokenValidityMinutes;

    @Async
    public void sendVendorApprovalEmail(String to, String firstName) {
        String subject = "🎉 Bienvenue sur DiblaDi — Votre compte vendeur est activé !";
        String html = buildApprovalHtml(firstName, to);
        sendHtmlEmail(to, subject, html);
    }

    @Async
    public void sendVendorRejectionEmail(String to, String firstName) {
        String subject = "Votre demande sur DiblaDi — Mise à jour";
        String html = buildRejectionHtml(firstName);
        sendHtmlEmail(to, subject, html);
    }

    @Async
    public void sendPasswordResetEmail(String to, String token) {
        String link = frontendBaseUrl() + "/reset-password?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);
        sendHtmlEmail(to, "Réinitialisation de votre mot de passe DiblaDi",
                buildPasswordResetHtml(link));
    }

    @Async
    public void sendGoogleSignInReminder(String to) {
        sendHtmlEmail(to, "Connexion à votre compte DiblaDi",
                buildAccountNoticeHtml("Connexion avec Google",
                        "Votre compte DiblaDi a été créé avec Google. Connectez-vous en utilisant le bouton « Continuer avec Google ».",
                        null));
    }

    @Async
    public void sendAccountStatusEmail(String to, boolean suspended, String reason) {
        String heading = suspended ? "Votre compte a été suspendu" : "Votre compte est réactivé";
        String message = suspended
                ? "L’accès à votre compte DiblaDi est temporairement suspendu."
                : "Vous pouvez de nouveau vous connecter à votre compte DiblaDi.";
        sendHtmlEmail(to, heading + " — DiblaDi",
                buildAccountNoticeHtml(heading, message, suspended ? reason : null));
    }

    private void sendHtmlEmail(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("[EmailService] Email envoyé à {} — sujet : {}", to, subject);
        } catch (MessagingException e) {
            log.error("[EmailService] Échec d'envoi à {} : {}", to, e.getMessage());
        }
    }

    private String buildApprovalHtml(String firstName, String email) {
        String content = """
            <h1 style="margin:0 0 20px;font-family:Arial,sans-serif;font-size:24px;line-height:1.3;color:#222222;">
              🎉 Bienvenue sur DiblaDi !
            </h1>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              La marketplace du made-in-Morocco
            </p>
            <h2 style="margin:24px 0 12px;font-family:Arial,sans-serif;font-size:18px;color:#222222;">Bonjour %s,</h2>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Nous avons le plaisir de vous informer que votre demande d'inscription en tant que vendeur sur
              <strong>DiblaDi</strong> a été <strong>approuvée</strong> !
            </p>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Votre compte est maintenant actif. Vous pouvez vous connecter avec votre email et le mot de passe choisi lors de votre inscription.
            </p>
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="margin:20px 0;background-color:#f7f7f7;border-left:4px solid #b30808;">
              <tr><td style="padding:14px 18px;font-family:Arial,sans-serif;font-size:14px;line-height:1.6;color:#333333;">
                📧 <strong>Email :</strong> %s
              </td></tr>
            </table>
            <table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:22px 0;">
              <tr><td bgcolor="#b30808" style="border-radius:5px;text-align:center;">
                <a href="%s/login" style="display:inline-block;padding:13px 24px;font-family:Arial,sans-serif;font-size:15px;font-weight:bold;color:#ffffff;text-decoration:none;">
                  Se connecter à mon espace vendeur
                </a>
              </td></tr>
            </table>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Nous vous recommandons de changer votre mot de passe via votre espace vendeur si nécessaire.
            </p>
            <p style="margin:24px 0 0;font-family:Arial,sans-serif;font-size:12px;line-height:1.6;color:#777777;">
              ⚠️ Si vous n'êtes pas à l'origine de cette demande, ignorez cet email et contactez notre support.
            </p>
            """.formatted(escapeHtml(firstName), escapeHtml(email), frontendBaseUrl());
        return buildEmailTemplate("", content,
                "&copy; 2026 DiblaDi — La marketplace du made-in-Morocco<br/>"
                        + "Cet email est automatique, merci de ne pas y répondre.");
    }

    private String buildRejectionHtml(String firstName) {
        String content = """
            <h1 style="margin:0 0 20px;font-family:Arial,sans-serif;font-size:24px;line-height:1.3;color:#222222;">
              Votre demande DiblaDi
            </h1>
            <h2 style="margin:0 0 12px;font-family:Arial,sans-serif;font-size:18px;color:#222222;">Bonjour %s,</h2>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Nous vous remercions d'avoir manifesté votre intérêt pour rejoindre la communauté DiblaDi.
            </p>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Après examen de votre dossier, nous sommes dans l'impossibilité de donner suite à votre demande d'inscription en tant que vendeur pour le moment.
            </p>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Nous vous souhaitons bonne continuation et restons à votre disposition si vous avez des questions via notre support.
            </p>
            <p style="margin:0;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Cordialement,<br/><strong>L'équipe DiblaDi</strong>
            </p>
            """.formatted(escapeHtml(firstName));
        return buildEmailTemplate("", content,
                "&copy; 2026 DiblaDi — La marketplace du made-in-Morocco<br/>"
                        + "Cet email est automatique, merci de ne pas y répondre.");
    }

    private String buildPasswordResetHtml(String link) {
        String safeLink = escapeHtml(link);
        String safeSupportEmail = escapeHtml(supportEmail);
        String content = """
            <h1 style="margin:0 0 18px;font-family:Arial,sans-serif;font-size:24px;line-height:1.3;color:#222222;">
              Réinitialisation de votre mot de passe
            </h1>
            <p style="margin:0 0 22px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Nous avons reçu une demande de réinitialisation du mot de passe associé à votre compte DiblaDi.
              Cliquez sur le bouton ci-dessous pour choisir un nouveau mot de passe et retrouver l'accès à votre compte.
            </p>
            <table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:0 auto 20px;">
              <tr><td bgcolor="#b30808" style="border-radius:5px;text-align:center;">
                <a href="%s" style="display:inline-block;padding:14px 26px;font-family:Arial,sans-serif;font-size:15px;font-weight:bold;color:#ffffff;text-decoration:none;">
                  Choisir un nouveau mot de passe
                </a>
              </td></tr>
            </table>
            <p style="margin:0 0 18px;font-family:Arial,sans-serif;font-size:13px;line-height:1.6;color:#555555;text-align:center;">
              Ce lien est valable %d minutes et ne peut être utilisé qu'une seule fois.
            </p>
            <p style="margin:0 0 8px;font-family:Arial,sans-serif;font-size:14px;line-height:1.6;color:#333333;">
              Si le bouton ne fonctionne pas, copiez ce lien dans votre navigateur :
            </p>
            <p style="margin:0 0 24px;font-family:Arial,sans-serif;font-size:13px;line-height:1.6;word-break:break-all;">
              <a href="%s" style="color:#b30808;text-decoration:underline;">%s</a>
            </p>
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="margin:0 0 24px;background-color:#fff8f8;border:1px solid #f0cccc;">
              <tr><td style="padding:16px;font-family:Arial,sans-serif;font-size:13px;line-height:1.7;color:#333333;">
                <strong style="color:#b30808;">Important pour votre sécurité</strong><br/>
                Vous n'êtes pas à l'origine de cette demande ? Ignorez cet e-mail, votre mot de passe reste inchangé.
                Ne transmettez jamais ce lien. DiblaDi ne vous demandera jamais votre mot de passe.
              </td></tr>
            </table>
            <p style="margin:0;font-family:Arial,sans-serif;font-size:13px;line-height:1.6;color:#555555;">
              Si le problème persiste, contactez-nous à
              <a href="mailto:%s" style="color:#b30808;text-decoration:underline;">%s</a>
            </p>
            """.formatted(safeLink, tokenValidityMinutes, safeLink, safeLink, safeSupportEmail, safeSupportEmail);
        String preheader = "Réinitialisez votre mot de passe DiblaDi. Ce lien est valable "
                + tokenValidityMinutes + " minutes.";
        return buildEmailTemplate(preheader, content,
                "&copy; 2026 DiblaDi — Cet e-mail est automatique, merci de ne pas y répondre.");
    }

    private String buildAccountNoticeHtml(String heading, String message, String reason) {
        String reasonBlock = reason == null || reason.isBlank()
                ? ""
                : "<p style=\"margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;\"><strong>Motif :</strong> "
                        + escapeHtml(reason) + "</p>";
        String content = """
            <h1 style="margin:0 0 20px;font-family:Arial,sans-serif;font-size:24px;line-height:1.3;color:#222222;">%s</h1>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">Bonjour,</p>
            <p style="margin:0 0 16px;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">%s</p>
            %s
            <p style="margin:0;font-family:Arial,sans-serif;font-size:15px;line-height:1.6;color:#333333;">
              Pour toute question, contactez le support DiblaDi.
            </p>
            """.formatted(escapeHtml(heading), escapeHtml(message), reasonBlock);
        return buildEmailTemplate("", content,
                "&copy; 2026 DiblaDi — Cet e-mail est automatique.");
    }

    private String buildEmailTemplate(String preheader, String content, String footer) {
        return """
            <!DOCTYPE html>
            <html lang="fr">
            <head>
              <meta charset="UTF-8"/>
              <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
              <title>DiblaDi</title>
            </head>
            <body style="margin:0;padding:0;background-color:#f4f4f4;">
              <div style="display:none;font-size:1px;color:#f4f4f4;line-height:1px;max-height:0;max-width:0;opacity:0;overflow:hidden;mso-hide:all;">
                %s
              </div>
              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="background-color:#f4f4f4;">
                <tr><td align="center" style="padding:24px 12px;">
                  <table role="presentation" width="600" cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;background-color:#ffffff;">
                    <tr><td align="center" style="padding:24px 20px 18px;background-color:#ffffff;border-bottom:3px solid #b30808;">
                      <img src="%s" width="140" alt="DiblaDi" style="display:block;width:140px;max-width:140px;height:auto;border:0;outline:none;text-decoration:none;"/>
                    </td></tr>
                    <tr><td style="padding:30px 28px;font-family:Arial,sans-serif;color:#333333;">
                      %s
                    </td></tr>
                    <tr><td align="center" style="padding:18px 24px;background-color:#f8f8f8;border-top:1px solid #eeeeee;font-family:Arial,sans-serif;font-size:12px;line-height:1.6;color:#888888;">
                      %s
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(escapeHtml(preheader), escapeHtml(logoUrl), content, footer);
    }

    private String frontendBaseUrl() {
        return frontendUrl.replaceAll("/+$", "");
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
