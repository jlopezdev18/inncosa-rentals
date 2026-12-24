/** Honduran phone numbers (users and clients): 8 digits, shown as 9999-9999. */

const COUNTRY_CODE = '504';
const LENGTH = 8;

/** Digits of what was typed or pasted, without the +504 prefix and capped at 8. */
function phoneDigits(value: string): string {
  let digits = value.replace(/\D/g, '');
  if (digits.length > LENGTH && digits.startsWith(COUNTRY_CODE)) digits = digits.slice(COUNTRY_CODE.length);
  return digits.slice(0, LENGTH);
}

/** Returns the 8 digits, or null when the value is not a Honduran number. Accepts "+504 9999-9999". */
export function normalizePhone(value: string): string | null {
  let digits = value.replace(/\D/g, '');
  if (digits.length === LENGTH + COUNTRY_CODE.length && digits.startsWith(COUNTRY_CODE)) digits = digits.slice(COUNTRY_CODE.length);
  return digits.length === LENGTH ? digits : null;
}

/** Formats while typing: keeps digits only, at most 8, with the dash after the fourth: 9999-9999. */
export function formatPhoneInput(value: string): string {
  const digits = phoneDigits(value);
  return digits.length > 4 ? `${digits.slice(0, 4)}-${digits.slice(4)}` : digits;
}

/** Form validator. The label names the field in the messages: "celular" or "teléfono". */
export function phoneValidator(label: 'celular' | 'teléfono') {
  return (value: string) => {
    if (!value.trim()) return `Escribe el número de ${label}.`;
    return normalizePhone(value) ? null : `El ${label} debe tener 8 dígitos, por ejemplo 9999-9999.`;
  };
}
