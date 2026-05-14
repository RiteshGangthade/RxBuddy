import { baseApi } from '../../app/api';
import type { ApiResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface Store {
  id: number;
  name: string;
  code: string;
  addressLine: string | null;
  city: string | null;
  state: string | null;
  pincode: string | null;
  phone: string | null;
  email: string | null;
  isPrimary: boolean;
  active: boolean;
  createdAt: string;
}

export interface CreateStoreRequest {
  name: string;
  code: string;
  addressLine?: string;
  city?: string;
  state?: string;
  pincode?: string;
  phone?: string;
  email?: string;
}

export interface UpdateStoreRequest extends Partial<CreateStoreRequest> {}

/* ── API ── */

const storeApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getStores: builder.query<ApiResponse<Store[]>, void>({
      query: () => '/v1/stores',
      providesTags: [{ type: 'Store', id: 'LIST' }],
    }),

    createStore: builder.mutation<ApiResponse<Store>, CreateStoreRequest>({
      query: (body) => ({ url: '/v1/stores', method: 'POST', body }),
      invalidatesTags: [{ type: 'Store', id: 'LIST' }],
    }),

    updateStore: builder.mutation<ApiResponse<Store>, { id: number; data: UpdateStoreRequest }>({
      query: ({ id, data }) => ({ url: `/v1/stores/${id}`, method: 'PUT', body: data }),
      invalidatesTags: [{ type: 'Store', id: 'LIST' }],
    }),

    toggleStoreActive: builder.mutation<ApiResponse<Store>, number>({
      query: (id) => ({ url: `/v1/stores/${id}/toggle-active`, method: 'PATCH' }),
      invalidatesTags: [{ type: 'Store', id: 'LIST' }],
    }),
  }),
});

export const {
  useGetStoresQuery,
  useCreateStoreMutation,
  useUpdateStoreMutation,
  useToggleStoreActiveMutation,
} = storeApi;
