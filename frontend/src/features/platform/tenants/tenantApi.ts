import { baseApi } from '../../../app/api';
import type { ApiResponse, PageResponse } from '../../../shared/types/api.types';

export interface Tenant {
  id: number;
  name: string;
  ownerName: string;
  phone: string;
  email: string | null;
  gstin: string | null;
  drugLicenseNo: string | null;
  addressLine: string | null;
  city: string | null;
  state: string | null;
  pincode: string | null;
  country: string | null;
  logoPath: string | null;
  isActive: boolean;
  planName: string | null;
  subscriptionStatus: string | null;
  storeCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateTenantRequest {
  name: string;
  ownerName: string;
  phone: string;
  email?: string;
  gstin?: string;
  drugLicenseNo?: string;
  addressLine?: string;
  city?: string;
  state?: string;
  pincode?: string;
  planCode?: string;
  adminPassword: string;
}

export interface UpdateTenantRequest {
  name?: string;
  ownerName?: string;
  phone?: string;
  email?: string;
  gstin?: string;
  drugLicenseNo?: string;
  addressLine?: string;
  city?: string;
  state?: string;
  pincode?: string;
}

interface GetTenantsParams {
  page: number;
  size: number;
  search?: string;
}

const tenantApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getTenants: builder.query<ApiResponse<PageResponse<Tenant>>, GetTenantsParams>({
      query: ({ page, size, search }) => {
        const params = new URLSearchParams({
          page: String(page),
          size: String(size),
        });
        if (search) params.set('search', search);
        return `/v1/admin/tenants?${params.toString()}`;
      },
      providesTags: (result) =>
        result?.data?.content
          ? [
              ...result.data.content.map(({ id }) => ({ type: 'Tenant' as const, id })),
              { type: 'Tenant', id: 'LIST' },
            ]
          : [{ type: 'Tenant', id: 'LIST' }],
    }),

    getTenantById: builder.query<ApiResponse<Tenant>, number>({
      query: (id) => `/v1/admin/tenants/${id}`,
      providesTags: (_result, _err, id) => [{ type: 'Tenant', id }],
    }),

    createTenant: builder.mutation<ApiResponse<Tenant>, CreateTenantRequest>({
      query: (body) => ({
        url: '/v1/admin/tenants',
        method: 'POST',
        body,
      }),
      invalidatesTags: [{ type: 'Tenant', id: 'LIST' }],
    }),

    updateTenant: builder.mutation<ApiResponse<Tenant>, { id: number; data: UpdateTenantRequest }>({
      query: ({ id, data }) => ({
        url: `/v1/admin/tenants/${id}`,
        method: 'PUT',
        body: data,
      }),
      invalidatesTags: (_result, _err, { id }) => [
        { type: 'Tenant', id },
        { type: 'Tenant', id: 'LIST' },
      ],
    }),

    toggleTenantActive: builder.mutation<ApiResponse<Tenant>, number>({
      query: (id) => ({
        url: `/v1/admin/tenants/${id}/toggle-active`,
        method: 'PATCH',
      }),
      invalidatesTags: (_result, _err, id) => [
        { type: 'Tenant', id },
        { type: 'Tenant', id: 'LIST' },
      ],
    }),
  }),
});

export const {
  useGetTenantsQuery,
  useGetTenantByIdQuery,
  useCreateTenantMutation,
  useUpdateTenantMutation,
  useToggleTenantActiveMutation,
} = tenantApi;
