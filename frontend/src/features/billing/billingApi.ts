import { baseApi } from '../../app/api';
import type { ApiResponse, PageResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface BillItem {
  id: number;
  productId: number;
  productName: string;
  quantity: number;
  unitPrice: number;
  discountPercentage: number;
  taxPercentage: number;
  taxAmount: number;
  totalAmount: number;
}

export interface BillPayment {
  id: number;
  paymentMode: 'CASH' | 'CARD' | 'UPI' | 'CREDIT';
  amount: number;
  referenceNumber: string | null;
  paymentDate: string;
}

export interface Bill {
  id: number;
  billNumber: string;
  customerId: number | null;
  customerName: string | null;
  customerPhone: string | null;
  doctorId: number | null;
  doctorName: string | null;
  subtotal: number;
  discountPercentage: number;
  discountAmount: number;
  taxAmount: number;
  totalAmount: number;
  paidAmount: number;
  balanceAmount: number;
  status: 'PAID' | 'PARTIAL' | 'UNPAID' | 'CANCELLED' | 'DRAFT';
  items: BillItem[];
  payments: BillPayment[];
  createdBy: string | null;
  createdAt: string;
}

export interface TodaySummary {
  totalSales: number;
  totalBills: number;
  totalCash: number;
  totalCard: number;
  totalUpi: number;
}

export interface CreateBillItemRequest {
  productId: number;
  quantity: number;
  unitPrice: number;
  discountPercentage?: number;
  taxPercentage?: number;
}

export interface CreateBillRequest {
  customerId?: number | null;
  doctorId?: number | null;
  discountPercentage?: number;
  items: CreateBillItemRequest[];
  payments: { paymentMode: string; amount: number; referenceNumber?: string }[];
  isDraft?: boolean;
}

export interface AddPaymentRequest {
  paymentMode: string;
  amount: number;
  referenceNumber?: string;
}

interface GetBillsParams {
  page: number;
  size: number;
  status?: string;
  startDate?: string;
  endDate?: string;
  search?: string;
}

/* ── API ── */

const billingApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getBills: builder.query<ApiResponse<PageResponse<Bill>>, GetBillsParams>({
      query: ({ page, size, status, startDate, endDate, search }) => {
        const params = new URLSearchParams({ page: String(page), size: String(size) });
        if (status) params.set('status', status);
        if (startDate) params.set('startDate', startDate);
        if (endDate) params.set('endDate', endDate);
        if (search) params.set('search', search);
        return `/v1/bills?${params.toString()}`;
      },
      providesTags: (result) =>
        result?.data?.content
          ? [
              ...result.data.content.map(({ id }) => ({ type: 'Bill' as const, id })),
              { type: 'Bill', id: 'LIST' },
            ]
          : [{ type: 'Bill', id: 'LIST' }],
    }),

    getBillById: builder.query<ApiResponse<Bill>, number>({
      query: (id) => `/v1/bills/${id}`,
      providesTags: (_r, _e, id) => [{ type: 'Bill', id }],
    }),

    createBill: builder.mutation<ApiResponse<Bill>, CreateBillRequest>({
      query: (body) => ({ url: '/v1/bills', method: 'POST', body }),
      invalidatesTags: [
        { type: 'Bill', id: 'LIST' },
        { type: 'Stock', id: 'LIST' },
        { type: 'Stock', id: 'MOVEMENTS' },
        { type: 'Product', id: 'LIST' },
      ],
    }),

    addPayment: builder.mutation<ApiResponse<Bill>, { billId: number; data: AddPaymentRequest }>({
      query: ({ billId, data }) => ({
        url: `/v1/bills/${billId}/payments`,
        method: 'POST',
        body: data,
      }),
      invalidatesTags: (_r, _e, { billId }) => [
        { type: 'Bill', id: billId },
        { type: 'Bill', id: 'LIST' },
      ],
    }),

    cancelBill: builder.mutation<ApiResponse<Bill>, number>({
      query: (id) => ({ url: `/v1/bills/${id}/cancel`, method: 'POST' }),
      invalidatesTags: (_r, _e, id) => [
        { type: 'Bill', id },
        { type: 'Bill', id: 'LIST' },
        { type: 'Stock', id: 'LIST' },
      ],
    }),

    getTodaySummary: builder.query<ApiResponse<TodaySummary>, void>({
      query: () => '/v1/bills/today-summary',
      providesTags: [{ type: 'Bill', id: 'SUMMARY' }],
    }),

    getBillReceipt: builder.query<Blob, number>({
      query: (id) => ({
        url: `/v1/bills/${id}/receipt`,
        responseHandler: (response: Response) => response.blob(),
      }),
    }),

    getCustomerRecentBills: builder.query<ApiResponse<Bill[]>, number>({
      query: (customerId) => `/v1/bills/customer/${customerId}/recent`,
    }),
  }),
});

export const {
  useGetBillsQuery,
  useGetBillByIdQuery,
  useCreateBillMutation,
  useAddPaymentMutation,
  useCancelBillMutation,
  useGetTodaySummaryQuery,
  useLazyGetBillReceiptQuery,
  useLazyGetCustomerRecentBillsQuery,
} = billingApi;
