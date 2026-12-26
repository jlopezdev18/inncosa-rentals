import {
  IconCalendarWeek, IconChartBar, IconTools, IconTruckDelivery, IconUsers, type Icon,
} from '@tabler/icons-react';

import type { Permission } from '@/features/auth/types';

export type PermissionItem = {
  permission: Permission;
  label: string;
  description: string;
  /** Only the superadmin has it; it cannot be given to a user. */
  superadminOnly?: boolean;
};

export type PermissionModule = { key: string; label: string; icon: Icon; items: PermissionItem[] };

/** The permission editor, one card per module. */
export const permissionModules: PermissionModule[] = [
  {
    key: 'clients', label: 'Clientes', icon: IconUsers, items: [
      { permission: 'CLIENTS_VIEW', label: 'Ver clientes', description: 'Buscar y consultar clientes.' },
      { permission: 'CLIENTS_CREATE', label: 'Agregar clientes', description: 'Registrar clientes nuevos.' },
      { permission: 'CLIENTS_EDIT', label: 'Editar clientes', description: 'Cambiar los datos de un cliente.' },
    ],
  },
  {
    key: 'rentals', label: 'Rentas', icon: IconTruckDelivery, items: [
      { permission: 'RENTALS_VIEW', label: 'Ver rentas', description: 'Lista y detalle de las rentas.' },
      { permission: 'RENTALS_CREATE', label: 'Crear rentas', description: 'Registrar una renta nueva.' },
      { permission: 'RENTALS_EDIT', label: 'Editar rentas', description: 'Fechas, máquinas, notas y extensiones.' },
      { permission: 'RENTALS_CANCEL', label: 'Cancelar rentas', description: 'Cancelar un borrador o una reserva que no ha salido.' },
      { permission: 'PAYMENTS_REGISTER', label: 'Registrar pagos', description: 'Abonos y pagos de una renta.' },
      { permission: 'PAYMENTS_VOID', label: 'Anular pagos', description: 'Revertir un pago registrado.', superadminOnly: true },
    ],
  },
  {
    key: 'calendar', label: 'Calendario', icon: IconCalendarWeek, items: [
      { permission: 'CALENDAR_VIEW', label: 'Ver calendario de máquinas', description: 'Ocupación y disponibilidad.' },
    ],
  },
  {
    key: 'equipment', label: 'Máquinas', icon: IconTools, items: [
      { permission: 'EQUIPMENT_VIEW', label: 'Ver máquinas', description: 'Inventario y estado de cada máquina.' },
      { permission: 'EQUIPMENT_EDIT', label: 'Agregar y editar máquinas', description: 'Alta, datos, notas y fotos.' },
      { permission: 'EQUIPMENT_STATUS', label: 'Cambiar estado', description: 'Mantenimiento o fuera de servicio.' },
    ],
  },
  {
    key: 'reports', label: 'Reportes', icon: IconChartBar, items: [
      { permission: 'REPORTS_VIEW', label: 'Ver reportes', description: 'Saldos, ingresos y uso de máquinas.' },
      { permission: 'AUDIT_VIEW', label: 'Ver historial de cambios', description: 'Quién cambió qué y cuándo.' },
    ],
  },
];

export const allPermissions: Permission[] = permissionModules.flatMap((module) => module.items.map((item) => item.permission));
export const grantablePermissions: Permission[] = permissionModules
  .flatMap((module) => module.items.filter((item) => !item.superadminOnly).map((item) => item.permission));

export type PermissionProfile = { key: string; label: string; description: string; permissions: Permission[] };

/** Quick starting points. They only fill in the switches; any permission can still be changed one by one. */
export const permissionProfiles: PermissionProfile[] = [
  {
    key: 'counter', label: 'Mostrador', description: 'Clientes, rentas y calendario',
    permissions: ['CLIENTS_VIEW', 'CLIENTS_CREATE', 'RENTALS_VIEW', 'RENTALS_CREATE', 'CALENDAR_VIEW'],
  },
  {
    key: 'yard', label: 'Entregas', description: 'Calendario y estado de máquinas',
    permissions: ['RENTALS_VIEW', 'CALENDAR_VIEW', 'EQUIPMENT_VIEW', 'EQUIPMENT_STATUS'],
  },
  {
    key: 'billing', label: 'Cobros', description: 'Rentas, pagos y saldos',
    permissions: ['CLIENTS_VIEW', 'RENTALS_VIEW', 'PAYMENTS_REGISTER', 'REPORTS_VIEW'],
  },
];

export const defaultUserPermissions = permissionProfiles[0]!.permissions;

/** The profile whose permissions are exactly these, or null when they were chosen by hand. */
export function matchingProfile(permissions: readonly Permission[]) {
  const chosen = new Set(permissions);
  return permissionProfiles.find((profile) =>
    profile.permissions.length === chosen.size && profile.permissions.every((permission) => chosen.has(permission))) ?? null;
}

/** "Perfil Mostrador · 5 de 14" for the users list. */
export function permissionSummary(permissions: readonly Permission[]) {
  const profile = matchingProfile(permissions);
  return `${profile ? `Perfil ${profile.label}` : 'Personalizado'} · ${permissions.length} de ${allPermissions.length}`;
}
