import { type ReactNode } from 'react';

interface FeatureGateProps {
  feature: string;
  children: ReactNode;
  fallback?: ReactNode;
}

/**
 * Feature gate component. Currently renders children unconditionally.
 * Feature checks will be wired up when the tenant features API is available.
 */
export function FeatureGate({ children, fallback: _fallback, feature: _feature }: FeatureGateProps) {
  // TODO: Check feature availability from tenant config
  return <>{children}</>;
}
