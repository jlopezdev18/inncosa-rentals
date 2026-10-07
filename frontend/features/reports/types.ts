import type { EquipmentStatus } from '@/features/equipment/types';
import type { PaymentMethod, RentalStatus } from '@/features/rentals/types';

export type ReportPage<T, S> = { records: T[]; total: number; page: number; size: number; summary: S };
export type PaginationFilter = { page: number; size: number };
export type EquipmentCategory = 'AVAILABLE' | 'RENTED' | 'OVERDUE' | 'EXPIRING';
export type EquipmentReportRecord = {
  equipmentId: string; equipmentCode: string; equipmentName: string; equipmentStatus: EquipmentStatus;
  rentalItemId: string | null; rentalId: string | null; clientId: string | null; clientName: string | null;
  status: RentalStatus | null; startDate: string | null; expectedReturnDate: string | null;
};
export type EquipmentSummary = { asOf: string; machineCount: number };
export type RentalReportRecord = {
  rentalId: string; clientId: string; clientName: string; status: RentalStatus; currency: 'HNL';
  machineCount: number; createdAt: string; grandTotal: number; totalPaid: number; pendingBalance: number;
};
export type RentalSummary = { grandTotal: number; totalPaid: number; pendingBalance: number; currency: 'HNL' };
export type PaymentReportRecord = {
  paymentId: string; rentalId: string; clientId: string; clientName: string; paymentDate: string;
  paymentMethod: PaymentMethod; reference: string | null; amount: number; currency: 'HNL';
};
export type PaymentSummary = { receivedTotal: number; currency: 'HNL' };
export type IncomeReportRecord = { date: string; paymentCount: number; amount: number };
export type IncomeSummary = PaymentSummary & { paymentCount: number };
export type DateFilter = PaginationFilter & { from: string; to: string; clientId?: string };
