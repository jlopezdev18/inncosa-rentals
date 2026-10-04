package com.inncosa.rentals.audit.service;

import com.inncosa.rentals.equipment.domain.*;
import com.inncosa.rentals.rentals.domain.*;
import com.inncosa.rentals.payments.domain.Payment;
import java.util.*;

// The only business fields allowed to enter audit values are explicitly selected here.
public final class BusinessAuditSnapshots {
    private BusinessAuditSnapshots() { }
    public static AuditSnapshot equipment(Equipment equipment) {
        return new AuditSnapshot().safe("code", equipment.getCode()).safe("year", equipment.getYear())
                .safe("status", equipment.getStatus().name()).text("name", equipment.getName())
                .text("description", equipment.getDescription()).text("brand", equipment.getBrand())
                .text("model", equipment.getModel()).text("mainPhotoKey", equipment.getMainPhotoKey());
    }
    public static AuditSnapshot rental(Rental rental) {
        return rental(rental.getClient().getId(), rental.getStatus(), rental.getCurrency(), rental.getItems());
    }
    public static AuditSnapshot rental(UUID clientId, RentalStatus status, String currency, List<RentalItem> items) {
        return new AuditSnapshot().safe("clientId", clientId.toString()).safe("status", status.name())
                .safe("currency", currency).safe("items", items.stream().map(item -> {
                    Map<String, Object> values = new LinkedHashMap<>();
                    values.put("equipmentId", item.getEquipment().getId().toString());
                    values.put("pricingType", item.getPricingType().name());
                    values.put("unitPrice", item.getUnitPrice().toPlainString());
                    values.put("quantity", item.getQuantity());
                    values.put("agreedPrice", item.getAgreedPrice().toPlainString());
                    values.put("startDate", item.getStartDate().toString());
                    values.put("expectedReturnDate", item.getExpectedReturnDate().toString());
                    values.put("actualReturnDate", item.getActualReturnDate() == null ? null : item.getActualReturnDate().toString());
                    values.put("status", item.getStatus().name());
                    return values;
                }).toList());
    }
    public static AuditSnapshot payment(Payment payment) {
        return new AuditSnapshot().safe("amount", payment.getAmount().toPlainString())
                .safe("paymentMethod", payment.getPaymentMethod().name()).safe("paymentDate", payment.getPaymentDate().toString())
                .safe("status", payment.getStatus().name()).text("reference", payment.getReference())
                .text("notes", payment.getNotes()).text("voidReason", payment.getVoidReason());
    }
    public static AuditSnapshot period(MaintenancePeriod period) {
        return new AuditSnapshot().safe("startDate", period.getStartDate().toString())
                .safe("endDate", period.getEndDate().toString()).safe("cancelled", period.getCancelledAt() != null)
                .text("reason", period.getReason());
    }
    public static AuditSnapshot extension(RentalExtension extension, RentalItem item) {
        return new AuditSnapshot().safe("rentalItemId", item.getId().toString())
                .safe("previousReturnDate", extension.getPreviousReturnDate().toString())
                .safe("newReturnDate", extension.getNewReturnDate().toString())
                .safe("additionalPrice", extension.getAdditionalPrice().toPlainString()).text("reason", extension.getReason());
    }
}
