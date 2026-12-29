package com.rental.platform.service;

import com.rental.platform.entity.Users;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    public record Sms(String to, String text) {}

    private final ApplicationEventPublisher events;

    @Value("${twilio.enabled}") private boolean enabled;
    @Value("${twilio.account-sid}") private String sid;
    @Value("${twilio.auth-token}") private String token;
    @Value("${twilio.from-number}") private String from;

    @PostConstruct
    void init() {
        if (enabled) Twilio.init(sid, token);
    }

    public void notify(Users u, String text) {
        if (!Boolean.TRUE.equals(u.getIsNotificationEnabled())
                || u.getPhoneNumber() == null || u.getCountryCode() == null) return;
        events.publishEvent(new Sms(u.getCountryCode() + u.getPhoneNumber(), text));
    }

    /** Sent only after the DB transaction commits, off the request thread. */
    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void send(Sms sms) {
        if (!enabled) {
            log.info("SMS disabled, skipped: {}", sms.text());
            return;
        }
        try {
            Message.creator(new PhoneNumber(sms.to()), new PhoneNumber(from), sms.text()).create();
        } catch (RuntimeException e) {
            log.warn("SMS failed: {}", e.getMessage());
        }
    }
}
