package com.inncosa.rentals.payments.service;

import com.inncosa.rentals.payments.domain.*;
import com.inncosa.rentals.payments.dto.*;
import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.service.*;
import com.inncosa.rentals.rentals.domain.*;
import com.inncosa.rentals.rentals.repository.RentalRepository;
import com.inncosa.rentals.shared.error.*;
import com.inncosa.rentals.shared.security.CurrentActor;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final RentalRepository rentals;
    private final AuditService audit;
    private final Clock clock;

    public PaymentService(RentalRepository rentals, AuditService audit, Clock clock) {
        this.rentals = rentals;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> list(UUID rentalId) {
        return rentals.findById(rentalId).orElseThrow(() -> missing("La renta"))
                .getPayments().stream().map(PaymentResponse::from).toList();
    }

    @Transactional
    public PaymentResponse create(UUID rentalId, PaymentRequest request) {
        Rental rental = locked(rentalId);
        var existing = rental.getPayments().stream().filter(p -> p.getRequestId().equals(request.requestId())).findFirst();
        if (existing.isPresent()) {
            if (!existing.get().matches(request)) throw new ConflictException("La solicitud ya fue usada con otros datos de pago");
            return PaymentResponse.from(existing.get());
        }
        if (rental.getStatus() == RentalStatus.CANCELLED) throw new ConflictException("La renta está cancelada");
        if (request.amount().compareTo(rental.getPendingBalance()) > 0) {
            throw new ConflictException("El importe supera el saldo pendiente de la renta");
        }
        if (request.paymentMethod() == PaymentMethod.CREDIT
                && rental.getCreditTotal().add(request.amount()).compareTo(rental.getGrandTotal()) > 0) {
            throw new ConflictException("El crédito registrado supera el total de la renta");
        }
        var now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        String user = CurrentActor.name();
        Payment payment = Payment.create(rental, request, now, user);
        rental.addPayment(payment, now, user);
        audit.record(AuditAction.CREATE, AuditEntityType.PAYMENT, payment.getId(), null, rentalId,
                new AuditSnapshot(), BusinessAuditSnapshots.payment(payment));
        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse voidPayment(UUID rentalId, UUID paymentId, PaymentVoidRequest request) {
        Rental rental = locked(rentalId);
        Payment payment = rental.getPayments().stream().filter(p -> p.getId().equals(paymentId)).findFirst()
                .orElseThrow(() -> missing("El pago de esta renta"));
        if (!payment.isRecorded()) {
            if (!payment.getVoidReason().equals(request.reason())) throw new ConflictException("El pago ya fue anulado con otra razón");
            return PaymentResponse.from(payment);
        }
        var now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        String user = CurrentActor.name();
        var previous = BusinessAuditSnapshots.payment(payment);
        payment.voidPayment(request.reason(), now, user);
        audit.record(AuditAction.VOID, AuditEntityType.PAYMENT, paymentId, null, rentalId,
                previous, BusinessAuditSnapshots.payment(payment));
        rental.touch(now, user);
        return PaymentResponse.from(payment);
    }

    private Rental locked(UUID id) { return rentals.findForUpdate(id).orElseThrow(() -> missing("La renta")); }
    private ResourceNotFoundException missing(String resource) { return new ResourceNotFoundException(resource + " no existe"); }
}
