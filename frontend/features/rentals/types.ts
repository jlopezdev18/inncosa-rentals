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
export type PaymentMethod = "CASH" | "TRANSFER" | "CARD" | "PAYMENT_LINK" | "CREDIT" | "OTHER";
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
type RentalItemBase = {
  equipmentId: string;
  pricingType: PricingType;
  startDate: string;
  expectedReturnDate: string;
};
/** The quantity is derived from the dates by the server; agreedPrice is the total value. */
export type RentalItemRequest = RentalItemBase & { agreedPrice: number };
/** payments are only accepted when creating: they are saved together with the rental. */
export type RentalRequest = { clientId: string; items: RentalItemRequest[]; payments?: PaymentRequest[] };

/** A machine and the dates it would be reserved for. */
export type AvailabilityWindow = { equipmentId: string; startDate: string; expectedReturnDate: string };
/** What already occupies a machine. A null endDate is a rental still waiting to be returned. */
export type AvailabilityConflict = {
  equipmentId: string; equipmentCode: string; source: 'RENTAL' | 'MAINTENANCE';
  referenceId: string; rentalItemId: string | null; startDate: string; endDate: string | null;
};
type Metadata = {
  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;
};
export type RentalItem = RentalItemBase &
  Metadata & {
    id: string;
    unitPrice: number;
    quantity: number;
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
  /** Set together once a draft or reservation is cancelled. */
  cancelledAt: string | null;
  cancelledBy: string | null;
  cancellationReason: string | null;
};
export const pricingTypes: Record<PricingType, string> = {
  DAILY: "Diaria",
  WEEKLY: "Semanal",
  MONTHLY: "Mensual",
  FIXED: "Fija",
};
const quantityWords: Record<PricingType, [string, string]> = {
  DAILY: ["día", "días"], WEEKLY: ["semana", "semanas"], MONTHLY: ["mes", "meses"], FIXED: ["periodo", "periodos"],
};
/** "3 días", "1 semana", "2 meses", "1 periodo". */
export const formatQuantity = (type: PricingType, quantity: number) =>
  `${quantity} ${quantityWords[type][quantity === 1 ? 0 : 1]}`;

const isoDate = /^\d{4}-\d{2}-\d{2}$/;
const toUtc = (date: string) => {
  const [year, month, day] = date.split("-").map(Number);
  return { year, month, day, time: Date.UTC(year, month - 1, day) };
};

/** Days between the start and return dates (the 17th to the 20th is 3), or null if incomplete. */
export function rentalDays(startDate: string, returnDate: string): number | null {
  if (!isoDate.test(startDate) || !isoDate.test(returnDate) || returnDate < startDate) return null;
  return Math.round((toUtc(returnDate).time - toUtc(startDate).time) / 86_400_000);
}

/**
 * Quantity derived from the dates, matching the backend's RentalPeriod: partial weeks or months
 * count as a full unit, every rental counts at least 1, and FIXED rentals always count 1.
 */
export function quantityFor(type: PricingType, startDate: string, returnDate: string): number | null {
  const days = rentalDays(startDate, returnDate);
  if (days === null) return null;
  let units: number;
  if (type === "FIXED") units = 1;
  else if (type === "DAILY") units = days;
  else if (type === "WEEKLY") units = Math.ceil(days / 7);
  else {
    const start = toUtc(startDate);
    const end = toUtc(returnDate);
    // Whole months like Java's ChronoUnit.MONTHS.between, then round up like start.plusMonths.
    let months = (end.year - start.year) * 12 + (end.month - start.month);
    if (end.day < start.day) months -= 1;
    const lastDay = new Date(Date.UTC(start.year, start.month - 1 + months + 1, 0)).getUTCDate();
    const reached = Date.UTC(start.year, start.month - 1 + months, Math.min(start.day, lastDay));
    units = reached < end.time ? months + 1 : months;
  }
  return Math.max(units, 1);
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
  PAYMENT_LINK: "Link de pago",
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
