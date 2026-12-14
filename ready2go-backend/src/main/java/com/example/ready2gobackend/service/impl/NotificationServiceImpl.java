package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.event.PaymentFailedEvent;
import com.example.ready2gobackend.event.StudentDocumentReviewedEvent;
import com.example.ready2gobackend.event.TicketAffectedByCancellationEvent;
import com.example.ready2gobackend.event.TicketPurchasedEvent;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.Payment;
import com.example.ready2gobackend.model.Ticket;
import com.example.ready2gobackend.model.User;
import com.example.ready2gobackend.model.enumerations.CancellationOutcome;
import com.example.ready2gobackend.model.enumerations.PaymentStatus;
import com.example.ready2gobackend.model.enumerations.StudentDocStatus;
import com.example.ready2gobackend.model.enumerations.TicketType;
import com.example.ready2gobackend.repository.PaymentRepository;
import com.example.ready2gobackend.repository.TicketRepository;
import com.example.ready2gobackend.repository.UserRepository;
import com.example.ready2gobackend.service.EmailService;
import com.example.ready2gobackend.service.NotificationService;
import com.example.ready2gobackend.service.QrCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

// Each method: (1) read what the email needs in a short read-only transaction,
// (2) build the QR code and send the email with NO transaction open (SMTP can be slow).
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String CURRENCY = "MKD";
    private static final String QR_CID = "ticket-qr";
    private static final int QR_SIZE_PX = 280;

    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final QrCodeService qrCodeService;
    private final TransactionTemplate readOnlyTx;

    public NotificationServiceImpl(TicketRepository ticketRepository,
                                   PaymentRepository paymentRepository,
                                   UserRepository userRepository,
                                   EmailService emailService,
                                   QrCodeService qrCodeService,
                                   PlatformTransactionManager transactionManager) {
        this.ticketRepository = ticketRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.qrCodeService = qrCodeService;
        this.readOnlyTx = new TransactionTemplate(transactionManager);
        this.readOnlyTx.setReadOnly(true);
    }

    // ---------- payment success: ticket + QR + receipt ----------

    @Override
    public void ticketPurchased(TicketPurchasedEvent event) {
        Mail mail = readOnlyTx.execute(status -> {
            Ticket ticket = findTicket(event.ticketId());
            Payment payment = findPayment(event.paymentId());

            Map<String, Object> vars = ticketVariables(ticket);
            vars.put("qrToken", ticket.getQrToken());
            vars.put("receiptNumber", payment.getReceiptNumber());
            vars.put("paidAt", format(payment.getCreatedAt()));
            vars.put("cardLast4", payment.getCardLast4());
            vars.put("originalPrice", money(ticket.getOriginalPrice()));
            vars.put("discountPercent", ticket.getDiscountPercent());
            vars.put("discountAmount", money(ticket.getOriginalPrice().subtract(ticket.getFinalPrice())));
            vars.put("finalPrice", money(payment.getAmount()));

            String subject = "Your Ready2Go ticket: " + ticket.getFromCity() + " → " + ticket.getToCity()
                    + ", " + format(ticket.getDepartureTime());
            return new Mail(ticket.getUser().getEmail(), subject, "ticket-purchased", vars, ticket.getQrToken());
        });

        byte[] qr = qrCodeService.toPng(mail.qrText(), QR_SIZE_PX);
        emailService.send(mail.to(), mail.subject(), mail.template(), mail.variables(), Map.of(QR_CID, qr));
    }

    // ---------- payment failure (declined card, or charge reversed) ----------

    @Override
    public void paymentFailed(PaymentFailedEvent event) {
        Mail mail = readOnlyTx.execute(status -> {
            Payment payment = findPayment(event.paymentId());
            User user = findUser(event.userId());

            Map<String, Object> vars = new HashMap<>();
            vars.put("amount", money(payment.getAmount()));
            vars.put("cardLast4", payment.getCardLast4());
            vars.put("attemptedAt", format(payment.getCreatedAt()));
            vars.put("reason", event.reason());
            // REFUNDED here = the card was charged, the ticket could not be created, and the charge was reversed
            vars.put("reversed", payment.getStatus() == PaymentStatus.REFUNDED);

            return new Mail(user.getEmail(), "Ready2Go payment failed", "payment-failed", vars, null);
        });
        emailService.send(mail.to(), mail.subject(), mail.template(), mail.variables(), Map.of());
    }

    // ---------- trip cancelled by the company ----------

    @Override
    public void ticketAffectedByCancellation(TicketAffectedByCancellationEvent event) {
        Mail mail = readOnlyTx.execute(status -> {
            Ticket ticket = findTicket(event.ticketId());
            boolean refunded = event.outcome() == CancellationOutcome.REFUNDED;

            Map<String, Object> vars = ticketVariables(ticket);
            vars.put("refunded", refunded);
            vars.put("reason", event.reason());
            vars.put("refundedAmount", money(event.refundedAmount()));
            vars.put("cardLast4", paymentRepository.findByTicket_Id(ticket.getId())
                    .map(Payment::getCardLast4).orElse(null));

            String subject = refunded
                    ? "Trip cancelled: " + ticket.getFromCity() + " → " + ticket.getToCity() + ", refund issued"
                    : "Return trip cancelled: " + ticket.getToCity() + " → " + ticket.getFromCity() + ", choose a new one";
            return new Mail(ticket.getUser().getEmail(), subject, "ticket-cancelled", vars, null);
        });
        emailService.send(mail.to(), mail.subject(), mail.template(), mail.variables(), Map.of());
    }

    // ---------- student document approved / rejected ----------

    @Override
    public void studentDocumentReviewed(StudentDocumentReviewedEvent event) {
        boolean approved = event.status() == StudentDocStatus.APPROVED;
        String to = readOnlyTx.execute(status -> findUser(event.userId()).getEmail());

        Map<String, Object> vars = new HashMap<>();
        vars.put("approved", approved);
        vars.put("validUntil", format(event.validUntil()));
        vars.put("rejectionReason", event.rejectionReason());

        String subject = approved
                ? "Your student status is approved"
                : "Your student document was rejected";
        emailService.send(to, subject, "student-document-reviewed", vars, Map.of());
    }

    // ---------- helpers ----------

    // Ticket snapshot fields shared by the purchase and cancellation emails
    private Map<String, Object> ticketVariables(Ticket t) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("ticketId", t.getId());
        vars.put("returnTicket", t.getTicketType() == TicketType.RETURN);
        vars.put("status", t.getStatus().name());
        vars.put("fromCity", t.getFromCity());
        vars.put("toCity", t.getToCity());
        vars.put("companyName", t.getCompanyName());
        vars.put("departure", format(t.getDepartureTime()));
        vars.put("arrival", format(t.getArrivalTime()));
        vars.put("seatNumber", t.getSeatNumber());
        vars.put("returnDeparture", format(t.getReturnDepartureTime()));
        vars.put("returnArrival", format(t.getReturnArrivalTime()));
        vars.put("returnSeatNumber", t.getReturnSeatNumber());
        vars.put("expiresAt", format(t.getExpiresAt()));
        return vars;
    }

    private static String format(LocalDateTime value) {
        return value == null ? null : value.format(DATE_TIME);
    }

    private static String format(LocalDate value) {
        return value == null ? null : value.format(DATE);
    }

    private static String money(BigDecimal amount) {
        return amount == null ? null : amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + CURRENCY;
    }

    private Ticket findTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
    }

    private Payment findPayment(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    // Everything needed to send, collected inside the transaction. qrText is null when there is no QR code.
    private record Mail(String to, String subject, String template, Map<String, Object> variables, String qrText) {
    }
}
