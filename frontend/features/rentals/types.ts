export type RentalStatus = 'DRAFT' | 'RESERVED';
export type PricingType = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'FIXED';
export type RentalItemRequest = {
  equipmentId: string;
  pricingType: PricingType;
  unitPrice: number;
  quantity: number;
  startDate: string;
  expectedReturnDate: string;
};
export type RentalRequest = { clientId: string; items: RentalItemRequest[] };
type Metadata = { createdAt: string; createdBy: string; updatedAt: string; updatedBy: string };
export type RentalItem = RentalItemRequest & Metadata & {
  id: string;
  equipmentCode: string;
  equipmentName: string;
  agreedPrice: number;
  status: RentalStatus;
};
export type Rental = Metadata & {
  id: string;
  clientId: string;
  clientName: string;
  currency: 'HNL';
  status: RentalStatus;
  subtotal: number;
  items: RentalItem[];
};
export const pricingTypes: Record<PricingType, string> = {
  DAILY: 'Diaria', WEEKLY: 'Semanal', MONTHLY: 'Mensual', FIXED: 'Fija',
};
export const rentalStatuses: Record<RentalStatus, { label: string; color: string }> = {
  DRAFT: { label: 'Borrador', color: 'gray' }, RESERVED: { label: 'Reservada', color: 'blue' },
};
export const formatMoney = (amount: number) =>
  new Intl.NumberFormat('es-HN', { style: 'currency', currency: 'HNL' }).format(amount);
export const formatDate = (date: string) => date.split('-').reverse().join('/');
