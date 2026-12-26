export type UserRole = 'SUPERADMIN' | 'ADMIN' | 'USER';

/** Same names as the backend's Permission enum. */
export type Permission =
  | 'CLIENTS_VIEW' | 'CLIENTS_CREATE' | 'CLIENTS_EDIT'
  | 'RENTALS_VIEW' | 'RENTALS_CREATE' | 'RENTALS_EDIT' | 'RENTALS_CANCEL' | 'PAYMENTS_REGISTER' | 'PAYMENTS_VOID'
  | 'CALENDAR_VIEW'
  | 'EQUIPMENT_VIEW' | 'EQUIPMENT_EDIT' | 'EQUIPMENT_STATUS'
  | 'REPORTS_VIEW' | 'AUDIT_VIEW';

export type CurrentUser = {
  id: string;
  name: string;
  /** Formatted as 9999-9999. */
  phone: string;
  email: string | null;
  role: UserRole;
  /** What the user may do: everything for SUPERADMIN, all but voiding payments for ADMIN, the granted ones for USER. */
  permissions: Permission[];
  /** True while the user still has the temporary password the admin gave them. */
  mustChangePassword: boolean;
};

export const roleLabels: Record<UserRole, string> = { SUPERADMIN: 'Superadmin', ADMIN: 'Admin', USER: 'Usuario' };

export const roleDescriptions: Record<UserRole, string> = {
  SUPERADMIN: 'Puede hacer todo, incluido gestionar administradores y anular pagos.',
  ADMIN: 'Puede hacer todo menos anular pagos. Gestiona a los usuarios y sus permisos.',
  USER: 'Solo hace lo que actives en sus permisos.',
};

/** Whether a user with this role may create, edit or deactivate users with the other role. Mirrors the backend. */
export function canManageRole(actor: UserRole, target: UserRole) {
  return actor === 'SUPERADMIN' || (actor === 'ADMIN' && target === 'USER');
}

export const MIN_PASSWORD_LENGTH = 8;

export function validateNewPassword(value: string) {
  if (!value) return 'Escribe la nueva contraseña.';
  return value.length < MIN_PASSWORD_LENGTH ? `Usa al menos ${MIN_PASSWORD_LENGTH} caracteres.` : null;
}
