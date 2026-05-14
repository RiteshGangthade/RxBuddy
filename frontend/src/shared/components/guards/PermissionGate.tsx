import { type ReactNode } from 'react';
import { useAppSelector } from '../../../app/hooks';

interface PermissionGateProps {
  permission: string;
  children: ReactNode;
}

/**
 * Simplified permission gate based on user role.
 * Maps permissions to allowed roles.
 */
const ROLE_HIERARCHY: Record<string, number> = {
  SUPER_ADMIN: 100,
  ADMIN: 80,
  PHARMACIST: 60,
  SALESMAN: 40,
  DOCTOR: 20,
};

const PERMISSION_MIN_ROLE: Record<string, string> = {
  'manage:tenants': 'SUPER_ADMIN',
  'manage:plans': 'SUPER_ADMIN',
  'manage:users': 'ADMIN',
  'manage:products': 'ADMIN',
  'manage:categories': 'ADMIN',
  'manage:settings': 'ADMIN',
  'manage:inventory': 'PHARMACIST',
  'manage:billing': 'SALESMAN',
  'view:reports': 'ADMIN',
  'view:dashboard': 'SALESMAN',
};

export function PermissionGate({ permission, children }: PermissionGateProps) {
  const { user } = useAppSelector((state) => state.auth);

  if (!user?.role) return null;

  const requiredRole = PERMISSION_MIN_ROLE[permission];
  if (!requiredRole) return <>{children}</>;

  const userLevel = ROLE_HIERARCHY[user.role] ?? 0;
  const requiredLevel = ROLE_HIERARCHY[requiredRole] ?? 0;

  if (userLevel >= requiredLevel) {
    return <>{children}</>;
  }

  return null;
}
