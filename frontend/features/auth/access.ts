import type { Permission } from './types';

/** Who may open a screen: any one of the permissions, or only the users that manage users. */
export type Access = { anyOf: Permission[] } | 'manage-users' | 'everyone';

const rentalsRead: Permission[] = ['RENTALS_VIEW', 'RENTALS_CREATE', 'RENTALS_EDIT', 'PAYMENTS_REGISTER'];
const equipmentRead: Permission[] = ['EQUIPMENT_VIEW', 'EQUIPMENT_EDIT', 'EQUIPMENT_STATUS'];

/** Most specific first. Mirrors what the API allows, so a screen never opens only to fail on its first request. */
const rules: { pattern: RegExp; access: Access }[] = [
  { pattern: /^\/rentals\/new$/, access: { anyOf: ['RENTALS_CREATE'] } },
  { pattern: /^\/rentals\/[^/]+\/edit$/, access: { anyOf: ['RENTALS_EDIT'] } },
  { pattern: /^\/rentals(\/|$)/, access: { anyOf: rentalsRead } },
  { pattern: /^\/calendar(\/|$)/, access: { anyOf: ['CALENDAR_VIEW'] } },
  { pattern: /^\/equipment\/new$/, access: { anyOf: ['EQUIPMENT_EDIT'] } },
  { pattern: /^\/equipment\/[^/]+\/edit$/, access: { anyOf: ['EQUIPMENT_EDIT', 'EQUIPMENT_STATUS'] } },
  { pattern: /^\/equipment\/[^/]+\/calendar$/, access: { anyOf: ['CALENDAR_VIEW'] } },
  { pattern: /^\/equipment(\/|$)/, access: { anyOf: equipmentRead } },
  { pattern: /^\/clients\/new$/, access: { anyOf: ['CLIENTS_CREATE'] } },
  { pattern: /^\/clients\/[^/]+\/edit$/, access: { anyOf: ['CLIENTS_EDIT'] } },
  { pattern: /^\/clients(\/|$)/, access: { anyOf: ['CLIENTS_VIEW', 'CLIENTS_EDIT'] } },
  { pattern: /^\/reports(\/|$)/, access: { anyOf: ['REPORTS_VIEW'] } },
  { pattern: /^\/users(\/|$)/, access: 'manage-users' },
];

export function accessFor(pathname: string): Access {
  return rules.find((rule) => rule.pattern.test(pathname))?.access ?? 'everyone';
}

export function isAllowed(access: Access, can: (permission: Permission) => boolean, canManageUsers: boolean) {
  if (access === 'everyone') return true;
  if (access === 'manage-users') return canManageUsers;
  return access.anyOf.some(can);
}
