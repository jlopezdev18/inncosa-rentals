export type EquipmentStatus = 'AVAILABLE' | 'RESERVED' | 'RENTED' | 'MAINTENANCE' | 'INACTIVE';

export type Equipment = {
  id: string;
  code: string;
  name: string;
  description: string;
  brand: string | null;
  model: string | null;
  year: number | null;
  status: EquipmentStatus;
  mainPhotoKey: string | null;
  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;
};

export type EquipmentRequest = Pick<
  Equipment,
  'name' | 'description' | 'brand' | 'model' | 'year' | 'mainPhotoKey'
>;

export const equipmentStatuses: Record<EquipmentStatus, { label: string; color: string }> = {
  AVAILABLE: { label: 'Disponible', color: 'green' },
  RESERVED: { label: 'Reservada', color: 'blue' },
  RENTED: { label: 'Rentada', color: 'orange' },
  MAINTENANCE: { label: 'Mantenimiento', color: 'yellow' },
  INACTIVE: { label: 'Inactiva', color: 'gray' },
};
