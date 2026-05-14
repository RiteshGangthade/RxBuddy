import { baseApi } from '../../app/api';
import type { ApiResponse, PageResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface Customer {
  id: number;
  name: string;
  phone: string;
  email: string | null;
  addressLine: string | null;
  city: string | null;
  state: string | null;
  pincode: string | null;
  dob: string | null;
  gender: 'MALE' | 'FEMALE' | 'OTHER' | null;
  customerType: 'REGULAR' | 'WHOLESALE' | 'VIP';
  allergies: string | null;
  notes: string | null;
  active: boolean;
  walletBalance: number;
  createdAt: string;
}

export interface CreateCustomerRequest {
  name: string;
  phone: string;
  email?: string;
  addressLine?: string;
  city?: string;
  state?: string;
  pincode?: string;
  dob?: string;
  gender?: string;
  customerType?: string;
  allergies?: string;
  notes?: string;
}

export interface UpdateCustomerRequest extends Partial<CreateCustomerRequest> {}

interface GetCustomersParams {
  page: number;
  size: number;
  search?: string;
}

/* ── API ── */

const customerApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getCustomers: builder.query<ApiResponse<PageResponse<Customer>>, GetCustomersParams>({
      query: ({ page, size, search }) => {
        const params = new URLSearchParams({ page: String(page), size: String(size) });
        if (search) params.set('search', search);
        return `/v1/customers?${params.toString()}`;
      },
      providesTags: (result) =>
        result?.data?.content
          ? [
              ...result.data.content.map(({ id }) => ({ type: 'Customer' as const, id })),
              { type: 'Customer', id: 'LIST' },
            ]
          : [{ type: 'Customer', id: 'LIST' }],
    }),

    getCustomerById: builder.query<ApiResponse<Customer>, number>({
      query: (id) => `/v1/customers/${id}`,
      providesTags: (_r, _e, id) => [{ type: 'Customer', id }],
    }),

    getCustomerByPhone: builder.query<ApiResponse<Customer>, string>({
      query: (phone) => `/v1/customers/by-phone?phone=${phone}`,
    }),

    createCustomer: builder.mutation<ApiResponse<Customer>, CreateCustomerRequest>({
      query: (body) => ({ url: '/v1/customers', method: 'POST', body }),
      invalidatesTags: [{ type: 'Customer', id: 'LIST' }],
    }),

    updateCustomer: builder.mutation<ApiResponse<Customer>, { id: number; data: UpdateCustomerRequest }>({
      query: ({ id, data }) => ({ url: `/v1/customers/${id}`, method: 'PUT', body: data }),
      invalidatesTags: (_r, _e, { id }) => [
        { type: 'Customer', id },
        { type: 'Customer', id: 'LIST' },
      ],
    }),

    deleteCustomer: builder.mutation<ApiResponse<void>, number>({
      query: (id) => ({ url: `/v1/customers/${id}`, method: 'DELETE' }),
      invalidatesTags: [{ type: 'Customer', id: 'LIST' }],
    }),
  }),
});

export const {
  useGetCustomersQuery,
  useGetCustomerByIdQuery,
  useLazyGetCustomerByPhoneQuery,
  useCreateCustomerMutation,
  useUpdateCustomerMutation,
  useDeleteCustomerMutation,
  useLazyGetCustomersQuery,
} = customerApi;
