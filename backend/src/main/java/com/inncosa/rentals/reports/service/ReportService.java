package com.inncosa.rentals.reports.service;

import static com.inncosa.rentals.reports.dto.ReportDtos.*;

import com.inncosa.rentals.reports.dto.ReportPage;
import com.inncosa.rentals.reports.repository.ReportRepository;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ReportService {
    private final ReportRepository reports;
    private final Clock clock;
    private final ZoneId zone;

    public ReportService(ReportRepository reports, Clock clock,
            @Value("${app.time-zone:America/Tegucigalpa}") String zone) {
        this.reports = reports;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }

    public ReportPage<EquipmentRow, EquipmentSummary> equipment(EquipmentCategory category, int days, int page, int size) {
        validatePage(page, size);
        if (category == null || days < 0 || days > 365) throw new BadRequestException("Categoría o días inválidos");
        return reports.equipment(category, LocalDate.now(clock.withZone(zone)), days, page, size);
    }

    public ReportPage<RentalRow, RentalSummary> rentalsByClient(UUID clientId, int page, int size) {
        validatePage(page, size);
        if (clientId == null) throw new BadRequestException("Selecciona un cliente");
        requireClient(clientId);
        return reports.rentals(clientId, false, page, size);
    }

    public ReportPage<RentalRow, RentalSummary> pendingBalances(UUID clientId, int page, int size) {
        validatePage(page, size);
        requireClient(clientId);
        return reports.rentals(clientId, true, page, size);
    }

    public ReportPage<PaymentRow, PaymentSummary> receivedPayments(LocalDate from, LocalDate to,
            UUID clientId, int page, int size) {
        validatePage(page, size);
        validateRange(from, to);
        requireClient(clientId);
        return reports.payments(from, to, clientId, page, size);
    }

    public ReportPage<IncomeRow, IncomeSummary> income(LocalDate from, LocalDate to, UUID clientId, int page, int size) {
        validatePage(page, size);
        validateRange(from, to);
        requireClient(clientId);
        return reports.income(from, to, clientId, page, size);
    }

    private void requireClient(UUID id) {
        if (id != null && !reports.clientExists(id)) throw new ResourceNotFoundException("Cliente no encontrado");
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new BadRequestException("Paginación inválida");
    }

    private static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) throw new BadRequestException("Rango de fechas inválido");
    }
}
