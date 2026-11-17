export type RentalStatus =
  | "DRAFT"
  | "RESERVED"
  | "ACTIVE"
  | "OVERDUE"
  | "RETURNED"
  | "CANCELLED";
export type PricingType = "DAILY" | "WEEKLY" | "MONTHLY" | "FIXED";
export type FinancialStatus =
  | "UNPAID"
  | "PARTIALLY_PAID"
  | "PAID"
  | "CREDIT_PENDING";
export type PaymentMethod = "CASH" | "TRANSFER" | "CARD" | "CREDIT" | "OTHER";
export type PaymentRequest = {
  requestId: string;
  amount: string;
  paymentMethod: PaymentMethod;
  reference: string;
  paymentDate: string;
  notes: string;
};
export type Payment = Omit<PaymentRequest, "amount" | "reference" | "notes"> & {
  id: string;
  amount: number;
  reference: string | null;
  notes: string | null;
  status: "RECORDED" | "VOIDED";
  createdAt: string;
  createdBy: string;
  voidedAt: string | null;
  voidedBy: string | null;
  voidReason: string | null;
};
export type ExtensionRequest = {
  requestId: string;
  newReturnDate: string;
  additionalPrice: string;
  reason: string;
};
export type RentalExtension = Omit<ExtensionRequest, "additionalPrice"> & {
  id: string;
  previousReturnDate: string;
  additionalPrice: number;
  createdAt: string;
  createdBy: string;
};
export type RentalItemRequest = {
  equipmentId: string;
  pricingType: PricingType;
  unitPrice: number;
  quantity: number;
  startDate: string;
  expectedReturnDate: string;
};
export type RentalRequest = { clientId: string; items: RentalItemRequest[] };
type Metadata = {
  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;
};
export type RentalItem = RentalItemRequest &
  Metadata & {
    id: string;
    equipmentCode: string;
    equipmentName: string;
    agreedPrice: number;
    actualReturnDate: string | null;
    status: RentalStatus;
    extensions: RentalExtension[];
  };
export type Rental = Metadata & {
  id: string;
  clientId: string;
  clientName: string;
  currency: "HNL";
  status: RentalStatus;
  subtotal: number;
  rentalSubtotal: number;
  extensionTotal: number;
  additionalCharges: number;
  grandTotal: number;
  totalPaid: number;
  pendingBalance: number;
  financialStatus: FinancialStatus;
  payments: Payment[];
  items: RentalItem[];
};
export const pricingTypes: Record<PricingType, string> = {
  DAILY: "Diaria",
  WEEKLY: "Semanal",
  MONTHLY: "Mensual",
  FIXED: "Fija",
};
/**
 * Expected return for an agreed quantity, matching the backend's RentalPeriod: the start date
 * plus N days, N weeks or N months (3 days from the 17th returns on the 20th). Returns null for
 * FIXED rentals, whose dates are free, or while the start date or quantity are incomplete.
 */
export function expectedReturnFor(type: PricingType, startDate: string, quantity: number | string): string | null {
  const amount = Number(quantity);
  if (type === "FIXED" || !/^\d{4}-\d{2}-\d{2}$/.test(startDate) || !Number.isInteger(amount) || amount < 1) return null;
  const [year, month, day] = startDate.split("-").map(Number);
  let result: Date;
  if (type === "MONTHLY") {
    // Like Java's plusMonths: Jan 31 + 1 month is Feb 28/29, not Mar 3.
    const target = new Date(Date.UTC(year, month - 1 + amount, 1));
    const lastDay = new Date(Date.UTC(target.getUTCFullYear(), target.getUTCMonth() + 1, 0)).getUTCDate();
    result = new Date(Date.UTC(target.getUTCFullYear(), target.getUTCMonth(), Math.min(day, lastDay)));
  } else {
    result = new Date(Date.UTC(year, month - 1, day + amount * (type === "WEEKLY" ? 7 : 1)));
  }
  return result.toISOString().slice(0, 10);
}
export const rentalStatuses: Record<
  RentalStatus,
  { label: string; color: string }
> = {
  DRAFT: { label: "Borrador", color: "gray" },
  RESERVED: { label: "Reservada", color: "blue" },
  ACTIVE: { label: "Activa", color: "green" },
  OVERDUE: { label: "Atrasada", color: "red" },
  RETURNED: { label: "Devuelta", color: "teal" },
  CANCELLED: { label: "Cancelada", color: "gray" },
};
export const formatMoney = (amount: number) =>
  new Intl.NumberFormat("es-HN", { style: "currency", currency: "HNL" }).format(
    amount,
  );
export const formatDate = (date: string) => date.split("-").reverse().join("/");
export const paymentMethods: Record<PaymentMethod, string> = {
  CASH: "Efectivo",
  TRANSFER: "Transferencia",
  CARD: "Tarjeta",
  CREDIT: "Crédito pendiente",
  OTHER: "Otro",
};
export const financialStatuses: Record<
  FinancialStatus,
  { label: string; color: string }
> = {
  UNPAID: { label: "Sin pagos", color: "gray" },
  PARTIALLY_PAID: { label: "Pago parcial", color: "orange" },
  PAID: { label: "Pagada", color: "green" },
  CREDIT_PENDING: { label: "Crédito pendiente", color: "blue" },
};
export const formatTimestamp = (date: string) =>
  new Intl.DateTimeFormat("es-HN", {
    dateStyle: "short",
    timeStyle: "short",
    timeZone: "America/Tegucigalpa",
  }).format(new Date(date));
export function todayInHonduras() {
  const parts = new Intl.DateTimeFormat("en-US", {
    timeZone: "America/Tegucigalpa",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(new Date());
  const part = (name: Intl.DateTimeFormatPartTypes) =>
    parts.find((p) => p.type === name)?.value;
  return `${part("year")}-${part("month")}-${part("day")}`;
}
