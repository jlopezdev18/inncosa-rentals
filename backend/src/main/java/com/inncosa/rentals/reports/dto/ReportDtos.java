package com.inncosa.rentals.reports.dto;

import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import com.inncosa.rentals.payments.domain.PaymentMethod;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ReportDtos {
    private ReportDtos() { }

    public enum EquipmentCategory { AVAILABLE, RENTED, OVERDUE, EXPIRING }

    public record EquipmentRow(UUID equipmentId, String equipmentCode, String equipmentName,
            EquipmentStatus equipmentStatus, UUID rentalItemId, UUID rentalId, UUID clientId,
            String clientName, RentalStatus status, LocalDate startDate, LocalDate expectedReturnDate) { }

    public record EquipmentSummary(LocalDate asOf, long machineCount) { }

    public record RentalRow(UUID rentalId, UUID clientId, String clientName, RentalStatus status,
            String currency, long machineCount, Instant createdAt, BigDecimal grandTotal,
            BigDecimal totalPaid, BigDecimal pendingBalance) { }

    public record RentalSummary(BigDecimal grandTotal, BigDecimal totalPaid,
            BigDecimal pendingBalance, String currency) { }

    public record PaymentRow(UUID paymentId, UUID rentalId, UUID clientId, String clientName,
            LocalDate paymentDate, PaymentMethod paymentMethod, String reference,
            BigDecimal amount, String currency) { }

    public record PaymentSummary(BigDecimal receivedTotal, String currency) { }

    public record IncomeRow(LocalDate date, long paymentCount, BigDecimal amount) { }

    public record IncomeSummary(BigDecimal receivedTotal, long paymentCount, String currency) { }
}
