package com.courtsync.utils;

import com.courtsync.models.MockEmail;
import com.courtsync.repositories.MockEmailRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Stores "sent" emails in Mongo instead of dispatching them. Students can read
 * them via /api/mock/emails to verify their flows.
 */
@Component
public class MockEmailSender {

    private static final Logger log = LoggerFactory.getLogger(MockEmailSender.class);

    private final MockEmailRepository repository;

    public MockEmailSender(MockEmailRepository repository) {
        this.repository = repository;
    }

    public MockEmail send(String to, String subject, String body, String type) {
        return send(to, subject, body, type, new HashMap<>());
    }

    public MockEmail send(String to, String subject, String body, String type, Map<String, Object> metadata) {
        MockEmail email = MockEmail.builder()
            .to(to)
            .subject(subject)
            .body(body)
            .type(type)
            .metadata(metadata)
            .build();
        MockEmail saved = repository.save(email);
        log.info("Mock email sent to {}: {}", to, subject);
        return saved;
    }
}
