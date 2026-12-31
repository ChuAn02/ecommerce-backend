package com.example.ecommerce.auth.service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import com.example.ecommerce.common.exception.ApiException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class AuthEmailService {
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String mailHost;
    private final URI publicUrl;

    public AuthEmailService(ObjectProvider<JavaMailSender> mailSender,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${auth.email.public-url:http://localhost:3000}") URI publicUrl) {
        this.mailSender = mailSender;
        this.mailHost = mailHost;
        this.publicUrl = publicUrl;
    }

    public void sendVerification(String email, String token) {
        send(email, "Xác thực địa chỉ email", "verify-email", token,
                "Mở liên kết sau để xác thực email của bạn:");
    }

    public void sendPasswordReset(String email, String token) {
        send(email, "Đặt lại mật khẩu", "reset-password", token,
                "Mở liên kết sau để đặt lại mật khẩu của bạn:");
    }

    private void send(String email, String subject, String path, String token, String introduction) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (mailHost.isBlank() || sender == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_DELIVERY_UNAVAILABLE",
                    "Email delivery is not configured");
        }
        String link = UriComponentsBuilder.fromUri(publicUrl).pathSegment(path)
                .queryParam("token", token).build().encode(StandardCharsets.UTF_8).toUriString();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject(subject);
        message.setText(introduction + "\n\n" + link + "\n\nLiên kết sẽ hết hạn sau một thời gian ngắn.");
        try {
            sender.send(message);
        } catch (MailException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_DELIVERY_UNAVAILABLE",
                    "Email could not be delivered");
        }
    }
}
