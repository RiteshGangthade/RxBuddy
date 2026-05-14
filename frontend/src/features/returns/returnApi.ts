import { baseApi } from '../../app/api';
import type { ApiResponse, PageResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface ReturnItem {
  id: number;
  productId: number;
  productName: string;
  quantity: number;
  unitPrice: number;
  amount: number;
  reason: string;
  restock: boolean;
}

export interface Return {
  id: number;
  returnNumber: string;
  billId: number;
  billNumber: string;
  customerId: number | null;
  customerName: string | null;
  totalAmount: number;
  refundAmount: number;
  status: 'PENDING' | 'COMPLETED' | 'REJECTED';
  items: ReturnItem[];
  notes: string | null;
  createdAt: string;
}

export interface CreditNote {
  id: number;
  noteNumber: string;
  type: 'RETURN' | 'ADJUSTMENT';
  amount: number;
  customerId: number | null;
  customerName: string | null;
  status: 'ACTIVE' | 'USED' | 'EXPIRED';
  createdAt: string;
}

export interface CreateReturnItemRequest {
  productId: number;
  quantity: number;
  reason: string;
  restock: boolean;
}

export interface CreateReturnRequest {
  billId: number;
  items: CreateReturnItemRequest[];
  notes?: string;
}

interface GetReturnsParams {
  page: number;
  size: number;
  status?: string;
}

/* ── API ── */

const returnApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getReturns: builder.query<ApiResponse<PageResponse<Return>>, GetReturnsParams>({
      query: ({ page, size, status }) => {
        const params = new URLSearchParams({ page: String(page), size: String(size) });
        if (status && status !== 'ALL') params.set('status', status);
        return `/v1/returns?${params.toString()}`;
      },
      providesTags: (result) =>
        result?.data?.content
          ? [
              ...result.data.content.map(({ id }) => ({ type: 'Return' as const, id })),
              { type: 'Return', id: 'LIST' },
            ]
          : [{ type: 'Return', id: 'LIST' }],
    }),

    getReturnById: builder.query<ApiResponse<Return>, number>({
      query: (id) => `/v1/returns/${id}`,
      providesTags: (_r, _e, id) => [{ type: 'Return', id }],
    }),

    createReturn: builder.mutation<ApiResponse<Return>, CreateReturnRequest>({
      query: (body) => ({ url: '/v1/returns', method: 'POST', body }),
      invalidatesTags: [{ type: 'Return', id: 'LIST' }, { type: 'Stock' }],
    }),

    approveReturn: builder.mutation<ApiResponse<Return>, number>({
      query: (id) => ({ url: `/v1/returns/${id}/approve`, method: 'POST' }),
      invalidatesTags: (_r, _e, id) => [
        { type: 'Return', id },
        { type: 'Return', id: 'LIST' },
        { type: 'CreditNote', id: 'LIST' },
        { type: 'Stock' },
      ],
    }),

    rejectReturn: builder.mutation<ApiResponse<Return>, number>({
      query: (id) => ({ url: `/v1/returns/${id}/reject`, method: 'POST' }),
      invalidatesTags: (_r, _e, id) => [
        { type: 'Return', id },
        { type: 'Return', id: 'LIST' },
      ],
    }),

    getCreditNotes: builder.query<ApiResponse<PageResponse<CreditNote>>, { page: number; size: number }>({
      query: ({ page, size }) => `/v1/returns/credit-notes?page=${page}&size=${size}`,
      providesTags: [{ type: 'CreditNote', id: 'LIST' }],
    }),
  }),
});

export const {
  useGetReturnsQuery,
  useGetReturnByIdQuery,
  useCreateReturnMutation,
  useApproveReturnMutation,
  useRejectReturnMutation,
  useGetCreditNotesQuery,
} = returnApi;
