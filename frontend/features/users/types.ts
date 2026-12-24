import type { Permission, UserRole } from '@/features/auth/types';

export type AppUser = {
  id: string;
  name: string;
  phone: string;
  email: string | null;
  role: UserRole;
  /** What the user may do: the granted ones for USER, everything the role allows otherwise. */
  permissions: Permission[];
  active: boolean;
  mustChangePassword: boolean;
  locked: boolean;
  lastLoginAt: string | null;
  createdAt: string;
};

export type UserRequest = {
  name: string;
  phone: string;
  email: string | null;
  role: UserRole;
  /** Only kept for USER. */
  permissions: Permission[];
};

/** The request that saves the user as it is now, to change only some fields. */
export function toRequest(user: AppUser): UserRequest {
  return { name: user.name, phone: user.phone, email: user.email, role: user.role, permissions: user.permissions };
}

/** The temporary password is only returned once, right after creating or resetting. */
export type UserWithTemporaryPassword = { user: AppUser; temporaryPassword: string };
