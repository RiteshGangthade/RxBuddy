import { baseApi } from '../../../app/api';
import type { ApiResponse } from '../../../shared/types/api.types';

export interface Subscription {
  id: number;
  tenantId: number;
  planId: number;
  planName: string;
  planCode: string;
  status: 'TRIAL' | 'ACTIVE' | 'EXPIRED' | 'CANCELLED' | 'GRACE';
  startDate: string;
  endDate: string;
  gracePeriodDays: number;
  daysRemaining: number;
  isValid: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface RenewSubscriptionRequest {
  tenantId: number;
  planId: number;
  months: number;
}

const subscriptionApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getSubscription: builder.query<ApiResponse<Subscription>, number>({
      query: (tenantId) => `/v1/admin/subscriptions/${tenantId}`,
      providesTags: (_result, _err, tenantId) => [
        { type: 'Subscription', id: tenantId },
      ],
    }),

    renewSubscription: builder.mutation<ApiResponse<Subscription>, RenewSubscriptionRequest>({
      query: ({ tenantId, planId, months }) => ({
        url: `/v1/admin/subscriptions/${tenantId}/renew?planId=${planId}&months=${months}`,
        method: 'POST',
      }),
      invalidatesTags: (_result, _err, { tenantId }) => [
        { type: 'Subscription', id: tenantId },
        { type: 'Tenant', id: tenantId },
      ],
    }),
  }),
});

export const {
  useGetSubscriptionQuery,
  useRenewSubscriptionMutation,
} = subscriptionApi;
