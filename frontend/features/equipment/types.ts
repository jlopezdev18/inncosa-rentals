export type EquipmentStatus = 'AVAILABLE' | 'RESERVED' | 'RENTED' | 'MAINTENANCE' | 'INACTIVE';

/** States a person can set by hand; RESERVED and RENTED come from confirmed rentals. */
export type ManualEquipmentStatus = 'AVAILABLE' | 'MAINTENANCE' | 'INACTIVE';

export type EquipmentPeriod = {
  kind: 'RESERVED' | 'RENTED' | 'MAINTENANCE';
  startDate: string;
  endDate: string;
  rentalId: string | null;
  clientName: string | null;
};

export type Equipment = {
  id: string;
  code: string;
  name: string;
  description: string;
  brand: string | null;
  model: string | null;
  year: number | null;
  /** Manually stored state. */
  status: EquipmentStatus;
  /** State to show: also reflects confirmed rentals and scheduled maintenance. */
  displayStatus: EquipmentStatus;
  periods: EquipmentPeriod[];
  mainPhotoKey: string | null;
  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;
};

export type EquipmentRequest = Pick<
  Equipment,
  'name' | 'description' | 'brand' | 'model' | 'year'
>;

export const equipmentStatuses: Record<EquipmentStatus, { label: string; color: string }> = {
  AVAILABLE: { label: 'Disponible', color: 'green' },
  RESERVED: { label: 'Reservada', color: 'blue' },
  RENTED: { label: 'Rentada', color: 'orange' },
  MAINTENANCE: { label: 'Mantenimiento', color: 'yellow' },
  INACTIVE: { label: 'Inactiva', color: 'gray' },
};

export const manualEquipmentStatuses: ManualEquipmentStatus[] = ['AVAILABLE', 'MAINTENANCE', 'INACTIVE'];

const dayFormat = new Intl.DateTimeFormat('es-HN', { day: 'numeric', month: 'short', timeZone: 'UTC' });

/** Formats inclusive ISO dates (yyyy-mm-dd) as "12 nov – 15 nov", or a single day. */
export function formatDateRange(start: string, end: string) {
  const format = (date: string) => dayFormat.format(new Date(`${date}T00:00:00Z`));
  return start === end ? format(start) : `${format(start)} – ${format(end)}`;
}
