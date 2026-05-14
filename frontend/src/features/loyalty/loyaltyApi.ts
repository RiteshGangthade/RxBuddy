import { baseApi } from '../../app/api';
import type { ApiResponse, PageResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface CustomerWallet {
  id: number;
  customerId: number;
  customerName: string;
  balance: number;
  totalEarned: number;
  totalRedeemed: number;
}

export interface WalletTransaction {
  id: number;
  walletId: number;
  type: 'CREDIT' | 'DEBIT';
  amount: number;
  balanceAfter: number;
  description: string;
  referenceType: string | null;
  referenceId: number | null;
  createdAt: string;
}

export interface LoyaltyConfig {
  id: number;
  categoryId: number | null;
  categoryName: string | null;
  productId: number | null;
  productName: string | null;
  pointsPercentage: number;
  configType: string;
  active: boolean;
}

export interface SaveLoyaltyConfigRequest {
  categoryId?: number;
  productId?: number;
  pointsPercentage: number;
}

export interface ManualWalletRequest {
  customerId: number;
  amount: number;
  description: string;
}

interface GetTransactionsParams {
  customerId: number;
  page: number;
  size: number;
}

/* ── API ── */

const loyaltyApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getWallet: builder.query<ApiResponse<CustomerWallet>, number>({
      query: (customerId) => `/v1/loyalty/wallet/${customerId}`,
      providesTags: (_r, _e, customerId) => [{ type: 'Wallet', id: customerId }],
    }),

    getWalletTransactions: builder.query<ApiResponse<PageResponse<WalletTransaction>>, GetTransactionsParams>({
      query: ({ customerId, page, size }) =>
        `/v1/loyalty/wallet/${customerId}/transactions?page=${page}&size=${size}`,
      providesTags: (_r, _e, { customerId }) => [{ type: 'WalletTransaction', id: customerId }],
    }),

    getLoyaltyConfigs: builder.query<ApiResponse<LoyaltyConfig[]>, void>({
      query: () => '/v1/loyalty/config',
      providesTags: [{ type: 'LoyaltyConfig', id: 'LIST' }],
    }),

    saveLoyaltyConfig: builder.mutation<ApiResponse<LoyaltyConfig>, SaveLoyaltyConfigRequest>({
      query: (body) => ({ url: '/v1/loyalty/config', method: 'POST', body }),
      invalidatesTags: [{ type: 'LoyaltyConfig', id: 'LIST' }],
    }),

    deleteLoyaltyConfig: builder.mutation<ApiResponse<void>, number>({
      query: (id) => ({ url: `/v1/loyalty/config/${id}`, method: 'DELETE' }),
      invalidatesTags: [{ type: 'LoyaltyConfig', id: 'LIST' }],
    }),

    manualCredit: builder.mutation<ApiResponse<WalletTransaction>, ManualWalletRequest>({
      query: (body) => ({ url: `/v1/loyalty/wallet/${body.customerId}/credit`, method: 'POST', body }),
      invalidatesTags: (_r, _e, { customerId }) => [
        { type: 'Wallet', id: customerId },
        { type: 'WalletTransaction', id: customerId },
      ],
    }),

    manualDebit: builder.mutation<ApiResponse<WalletTransaction>, ManualWalletRequest>({
      query: (body) => ({ url: `/v1/loyalty/wallet/${body.customerId}/debit`, method: 'POST', body }),
      invalidatesTags: (_r, _e, { customerId }) => [
        { type: 'Wallet', id: customerId },
        { type: 'WalletTransaction', id: customerId },
      ],
    }),
  }),
});

export const {
  useLazyGetWalletQuery,
  useGetWalletTransactionsQuery,
  useGetLoyaltyConfigsQuery,
  useSaveLoyaltyConfigMutation,
  useDeleteLoyaltyConfigMutation,
  useManualCreditMutation,
  useManualDebitMutation,
} = loyaltyApi;
