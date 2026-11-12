package com.force.employee_management.payroll.service;

import com.force.employee_management.common.exception.BusinessException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.http.client.autoconfigure.HttpClientAutoConfiguration;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GmailEmailClientTest {
    @Test
    void applicationStartsWithoutCredentialsAndReadsGmailEnvironmentProperties() {
        var runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(HttpClientAutoConfiguration.class, RestClientAutoConfiguration.class))
                .withBean(GmailEmailClient.class);
        runner.run(context -> {
            assertNull(context.getStartupFailure());
            assertThrows(BusinessException.class, () -> context.getBean(GmailEmailClient.class).sender());
        });
        runner.withPropertyValues("app.payslip-email.gmail-user=payroll@gmail.com",
                "app.payslip-email.gmail-client-id=test-client", "app.payslip-email.gmail-client-secret=test-secret",
                "app.payslip-email.gmail-refresh-token=test-refresh").run(context ->
                assertEquals("payroll@gmail.com", context.getBean(GmailEmailClient.class).sender()));
    }

    @Test
    void createsUtf8MimeWithPdfAttachmentAndBase64UrlEncoding() throws Exception {
        GmailEmailClient client = client(RestClient.builder());
        String json = client.prepareRequest("employee@example.test", "Payslip | Demo", "Dear \u00c9mile",
                new byte[]{1, 2, 3}, "payslip.pdf", "payslip-reference");
        String raw = JsonMapper.builder().build().readTree(json).get("raw").asText();
        assertFalse(raw.contains("="));
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()),
                new ByteArrayInputStream(Base64.getUrlDecoder().decode(raw)));
        assertEquals("Payslip | Demo", message.getSubject());
        assertEquals("employee@example.test", message.getAllRecipients()[0].toString());
        assertTrue(message.getFrom()[0].toString().contains("payroll@gmail.com"));
        assertEquals("<payslip-reference@gmail.com>", message.getMessageID());
        MimeMultipart multipart = (MimeMultipart) message.getContent();
        assertEquals("Dear \u00c9mile", multipart.getBodyPart(0).getContent());
        assertEquals("payslip.pdf", multipart.getBodyPart(1).getFileName());
        assertTrue(multipart.getBodyPart(1).isMimeType("application/pdf"));
        assertArrayEquals(new byte[]{1, 2, 3}, multipart.getBodyPart(1).getInputStream().readAllBytes());
    }

    @Test
    void exchangesRefreshTokenAndPostsRawMimeToExplicitConfiguredAccount() {
        RestClient.Builder builder = spy(RestClient.builder());
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        doReturn(builder).when(builder).requestFactory(any(ClientHttpRequestFactory.class));
        GmailEmailClient client = client(builder);
        server.expect(requestTo("https://oauth2.googleapis.com/token"))
                .andExpect(content().contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().string("client_id=test-client&client_secret=test-secret&refresh_token=test-refresh&grant_type=refresh_token"))
                .andRespond(withSuccess("{\"access_token\":\"test-access\",\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/payroll%40gmail.com/messages/send"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-access"))
                .andExpect(headerDoesNotExist("Idempotency-Key"))
                .andExpect(content().string("{\"raw\":\"test-mime\"}"))
                .andRespond(withSuccess("{\"id\":\"gmail-1\"}", MediaType.APPLICATION_JSON));
        assertEquals("gmail-1", client.send("{\"raw\":\"test-mime\"}", client.accessToken()));
        server.verify();
    }

    @Test
    void oauthAndSendFailuresAreExplicitAndDoNotExposeResponseSecrets() {
        RestClient.Builder builder = spy(RestClient.builder());
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        doReturn(builder).when(builder).requestFactory(any(ClientHttpRequestFactory.class));
        GmailEmailClient client = client(builder);
        server.expect(requestTo("https://oauth2.googleapis.com/token"))
                .andRespond(withBadRequest().body("secret refresh details"));
        server.expect(requestTo("https://oauth2.googleapis.com/token"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/payroll%40gmail.com/messages/send"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.FORBIDDEN).body("private provider details"));
        var failure = assertThrows(PayslipEmailException.class, client::accessToken);
        assertTrue(failure.getMessage().contains("No email was attempted"));
        assertFalse(failure.getMessage().contains("secret"));
        assertThrows(PayslipEmailException.class, client::accessToken);
        failure = assertThrows(PayslipEmailException.class, () -> client.send("{}", "test-access"));
        assertTrue(failure.getMessage().contains("403"));
        assertFalse(failure.getMessage().contains("private"));
        server.verify();
    }

    @Test
    void timeoutAndMissingSendIdRequireReconciliation() {
        RestClient.Builder builder = spy(RestClient.builder());
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        doReturn(builder).when(builder).requestFactory(any(ClientHttpRequestFactory.class));
        GmailEmailClient client = client(builder);
        server.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/payroll%40gmail.com/messages/send"))
                .andRespond(withException(new java.io.IOException("private transport detail")));
        server.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/payroll%40gmail.com/messages/send"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertTrue(assertThrows(PayslipEmailException.class, () -> client.send("{}", "test-access"))
                .getMessage().contains("uncertain"));
        assertThrows(PayslipEmailException.class, () -> client.send("{}", "test-access"));
        server.verify();
    }

    private GmailEmailClient client(RestClient.Builder builder) {
        return new GmailEmailClient(builder, "payroll@gmail.com", "test-client", "test-secret", "test-refresh");
    }
}
