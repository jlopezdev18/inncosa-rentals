import type { RentalStatus } from '@/features/rentals/types';

export const eventTypes = {
  RENTAL: 'Rentas', DELIVERY: 'Entregas previstas', EXPECTED_RETURN: 'Devoluciones esperadas',
  RETURN: 'Devoluciones registradas', EXTENSION: 'Extensiones', MAINTENANCE: 'Mantenimiento',
} as const;
export type EventType = keyof typeof eventTypes;
export type CalendarEvent = {
  id: string; type: EventType; title: string; startDate: string; endDate: string | null;
  equipmentId: string; equipmentCode: string; equipmentName: string;
  rentalId: string | null; rentalItemId: string | null; clientId: string | null; clientName: string | null;
  extensionId: string | null; maintenanceId: string | null; status: RentalStatus | null;
  overdueDays: number; openEnded: boolean; expectedReturnDate: string | null; actualReturnDate: string | null;
  previousReturnDate: string | null; newReturnDate: string | null; reason: string | null;
};
export type CalendarResponse = { from: string; to: string; today: string; timeZone: string; events: CalendarEvent[] };
export type CalendarFilters = { from: string; to: string; equipmentId?: string; types: EventType[]; status?: RentalStatus };
