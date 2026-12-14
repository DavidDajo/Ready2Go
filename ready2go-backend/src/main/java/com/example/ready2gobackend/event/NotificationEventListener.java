package com.example.ready2gobackend.event;

import com.example.ready2gobackend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Emails are sent only AFTER the transaction that published the event commits (a rolled-back purchase sends nothing),
// on a background thread (the HTTP response does not wait for SMTP).
// A failed email is logged and never affects the booking itself.
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationService notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(TicketPurchasedEvent event) {
        run(event, () -> notificationService.ticketPurchased(event));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(PaymentFailedEvent event) {
        run(event, () -> notificationService.paymentFailed(event));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(TicketAffectedByCancellationEvent event) {
        run(event, () -> notificationService.ticketAffectedByCancellation(event));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(StudentDocumentReviewedEvent event) {
        run(event, () -> notificationService.studentDocumentReviewed(event));
    }

    private void run(Object event, Runnable send) {
        try {
            send.run();
        } catch (RuntimeException e) {
            log.error("Could not send the email for {}", event, e);
        }
    }
}
