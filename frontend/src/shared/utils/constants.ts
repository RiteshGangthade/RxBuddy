export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api';

export const STORAGE_KEYS = {
  ACCESS_TOKEN: 'rxbuddy_access_token',
  REFRESH_TOKEN: 'rxbuddy_refresh_token',
  USER: 'rxbuddy_user',
} as const;

export const DEFAULT_PAGE_SIZE = 20;

export const PAGE_SIZE_OPTIONS = [10, 20, 50, 100] as const;
