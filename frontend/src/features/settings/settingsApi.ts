import { baseApi } from '../../app/api';
import type { ApiResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface TenantConfig {
  id: number;
  key: string;
  value: string;
  description: string | null;
}

export interface TaxConfig {
  id: number;
  name: string;
  hsnCode: string;
  gstRate: number;
  cgstRate: number;
  sgstRate: number;
  igstRate: number;
  active: boolean;
}

export interface ThemeConfig {
  storeNameDisplay: string;
  primaryColor: string;
  secondaryColor: string;
  accentColor: string;
  receiptHeader: string;
  receiptFooter: string;
  logoUrl?: string | null;
  faviconUrl?: string | null;
}

export interface SaveConfigRequest {
  key: string;
  value: string;
  description?: string;
}

export interface DiscountConfig {
  id: number;
  configType: string;
  categoryId: number | null;
  productId: number | null;
  discountPercentage: number;
  customerType: string | null;
  isActive: boolean;
  createdAt: string;
}

export interface CreateDiscountConfigRequest {
  categoryId?: number | null;
  productId?: number | null;
  discountPercentage: number;
  customerType?: string | null;
}

export interface CreateTaxConfigRequest {
  name: string;
  hsnCode: string;
  gstRate: number;
}

export interface UpdateTaxConfigRequest extends Partial<CreateTaxConfigRequest> {}

/* ── API ── */

const settingsApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getConfigs: builder.query<ApiResponse<TenantConfig[]>, void>({
      query: () => '/v1/config/settings',
      providesTags: [{ type: 'Config', id: 'LIST' }],
    }),

    saveConfig: builder.mutation<ApiResponse<TenantConfig>, SaveConfigRequest>({
      query: (body) => ({ url: '/v1/config/settings', method: 'POST', body }),
      invalidatesTags: [{ type: 'Config', id: 'LIST' }],
    }),

    deleteConfig: builder.mutation<ApiResponse<void>, string>({
      query: (key) => ({ url: `/v1/config/settings/${key}`, method: 'DELETE' }),
      invalidatesTags: [{ type: 'Config', id: 'LIST' }],
    }),

    getTheme: builder.query<ApiResponse<ThemeConfig>, void>({
      query: () => '/v1/config/theme',
      providesTags: [{ type: 'Theme', id: 'CURRENT' }],
    }),

    saveTheme: builder.mutation<ApiResponse<ThemeConfig>, ThemeConfig>({
      query: (body) => ({ url: '/v1/config/theme', method: 'PUT', body }),
      invalidatesTags: [{ type: 'Theme', id: 'CURRENT' }],
    }),

    getTaxConfigs: builder.query<ApiResponse<TaxConfig[]>, void>({
      query: () => '/v1/tax-config',
      providesTags: [{ type: 'TaxConfig', id: 'LIST' }],
    }),

    createTaxConfig: builder.mutation<ApiResponse<TaxConfig>, CreateTaxConfigRequest>({
      query: (body) => ({ url: '/v1/tax-config', method: 'POST', body }),
      invalidatesTags: [{ type: 'TaxConfig', id: 'LIST' }],
    }),

    updateTaxConfig: builder.mutation<ApiResponse<TaxConfig>, { id: number; data: UpdateTaxConfigRequest }>({
      query: ({ id, data }) => ({ url: `/v1/tax-config/${id}`, method: 'PUT', body: data }),
      invalidatesTags: [{ type: 'TaxConfig', id: 'LIST' }],
    }),

    deleteTaxConfig: builder.mutation<ApiResponse<void>, number>({
      query: (id) => ({ url: `/v1/tax-config/${id}`, method: 'DELETE' }),
      invalidatesTags: [{ type: 'TaxConfig', id: 'LIST' }],
    }),

    // Discount Configuration
    getDiscountConfigs: builder.query<ApiResponse<DiscountConfig[]>, void>({
      query: () => '/v1/config/discounts',
      providesTags: [{ type: 'DiscountConfig', id: 'LIST' }],
    }),

    saveDiscountConfig: builder.mutation<ApiResponse<DiscountConfig>, CreateDiscountConfigRequest>({
      query: (body) => ({ url: '/v1/config/discounts', method: 'POST', body }),
      invalidatesTags: [{ type: 'DiscountConfig', id: 'LIST' }],
    }),

    deleteDiscountConfig: builder.mutation<ApiResponse<void>, number>({
      query: (id) => ({ url: `/v1/config/discounts/${id}`, method: 'DELETE' }),
      invalidatesTags: [{ type: 'DiscountConfig', id: 'LIST' }],
    }),
  }),
});

export const {
  useGetConfigsQuery,
  useSaveConfigMutation,
  useDeleteConfigMutation,
  useGetThemeQuery,
  useSaveThemeMutation,
  useGetTaxConfigsQuery,
  useCreateTaxConfigMutation,
  useUpdateTaxConfigMutation,
  useDeleteTaxConfigMutation,
  useGetDiscountConfigsQuery,
  useSaveDiscountConfigMutation,
  useDeleteDiscountConfigMutation,
} = settingsApi;
