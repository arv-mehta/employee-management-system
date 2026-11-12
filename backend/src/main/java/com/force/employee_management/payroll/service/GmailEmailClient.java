package com.force.employee_management.payroll.service;

import com.force.employee_management.common.exception.BusinessException;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.Properties;

@Service
public class GmailEmailClient {
    private static final Logger log = LoggerFactory.getLogger(GmailEmailClient.class);
    private final RestClient client;
    private final String user;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;

    public GmailEmailClient(RestClient.Builder builder,
                            @Value("${app.payslip-email.gmail-user:}") String user,
                            @Value("${app.payslip-email.gmail-client-id:}") String clientId,
                            @Value("${app.payslip-email.gmail-client-secret:}") String clientSecret,
                            @Value("${app.payslip-email.gmail-refresh-token:}") String refreshToken) {
        this.user = user;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        factory.setReadTimeout(Duration.ofSeconds(30));
        client = builder.requestFactory(factory).build();
    }

    public String sender() {
        if (user.isBlank() || clientId.isBlank() || clientSecret.isBlank() || refreshToken.isBlank()) {
            throw new BusinessException(
                    "Payslip email is not configured; set GMAIL_USER, GMAIL_CLIENT_ID, GMAIL_CLIENT_SECRET and GMAIL_REFRESH_TOKEN");
        }
        if (!user.matches("^[^\\s@,;<>]+@[^\\s@,;<>]+\\.[^\\s@,;<>]+$")) {
            throw new BusinessException("GMAIL_USER must be a single email address for the authorized Google account");
        }
        return user;
    }

    public String prepareRequest(String recipient, String subject, String body, byte[] pdf,
                                 String filename, String reference) {
        try {
            MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
            message.setFrom(new InternetAddress(sender(), "BuildTrack Payroll", "UTF-8"));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient, true));
            message.setSubject(subject, "UTF-8");
            message.setSentDate(new Date());
            MimeBodyPart text = new MimeBodyPart();
            text.setText(body, "UTF-8");
            MimeBodyPart attachment = new MimeBodyPart();
            attachment.setDataHandler(new jakarta.activation.DataHandler(new ByteArrayDataSource(pdf, "application/pdf")));
            attachment.setFileName(filename);
            attachment.setDisposition(MimeBodyPart.ATTACHMENT);
            MimeMultipart multipart = new MimeMultipart("mixed");
            multipart.addBodyPart(text);
            multipart.addBodyPart(attachment);
            message.setContent(multipart);
            message.saveChanges();
            // This is a reconciliation reference, not a Gmail duplicate-send guarantee.
            message.setHeader("Message-ID", "<" + reference + "@" + user.substring(user.indexOf('@') + 1) + ">");
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            message.writeTo(output);
            return JsonMapper.builder().build().writeValueAsString(Map.of(
                    "raw", Base64.getUrlEncoder().withoutPadding().encodeToString(output.toByteArray())));
        } catch (MessagingException | IOException exception) {
            log.warn("Could not construct payslip MIME message ({})", exception.getClass().getSimpleName());
            throw new BusinessException("Could not prepare the payslip email attachment");
        }
    }

    public String accessToken() {
        sender();
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");
        try {
            TokenResponse response = client.post().uri("https://oauth2.googleapis.com/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                    .retrieve().body(TokenResponse.class);
            if (response == null || response.access_token() == null || response.access_token().isBlank()
                    || !"Bearer".equalsIgnoreCase(response.token_type())) {
                log.warn("Google OAuth returned an invalid access-token response");
                throw new PayslipEmailException("Google authorization failed; no email was attempted");
            }
            return response.access_token();
        } catch (RestClientResponseException exception) {
            log.warn("Google OAuth refresh failed with HTTP {}", exception.getStatusCode().value());
            throw new PayslipEmailException("Google authorization failed (HTTP " + exception.getStatusCode().value()
                    + "); check OAuth credentials and consent. No email was attempted");
        } catch (RestClientException exception) {
            log.warn("Google OAuth communication failed ({})", exception.getClass().getSimpleName());
            throw new PayslipEmailException("Could not refresh Google authorization; no email was attempted. Retry later");
        }
    }

    public String send(String requestJson, String accessToken) {
        try {
            // The explicit account prevents a token for another mailbox from sending as users/me.
            EmailAcceptance response = client.post()
                    .uri("https://gmail.googleapis.com/gmail/v1/users/{user}/messages/send", sender())
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON).body(requestJson)
                    .retrieve().body(EmailAcceptance.class);
            if (response == null || response.id() == null || response.id().isBlank()) {
                log.warn("Gmail returned a send response without a message ID");
                throw new PayslipEmailException("Gmail acceptance is uncertain; reconcile this payslip in the sender's Sent folder");
            }
            return response.id();
        } catch (RestClientResponseException exception) {
            log.warn("Gmail send returned HTTP {}", exception.getStatusCode().value());
            throw new PayslipEmailException("Gmail send failed (HTTP " + exception.getStatusCode().value()
                    + "); reconcile this payslip before any further send attempt");
        } catch (RestClientException exception) {
            log.warn("Gmail send communication failed ({})", exception.getClass().getSimpleName());
            throw new PayslipEmailException("Gmail acceptance is uncertain; reconcile this payslip in the sender's Sent folder");
        }
    }

    private record TokenResponse(String access_token, String token_type) {
    }

    private record EmailAcceptance(String id) {
    }
}
