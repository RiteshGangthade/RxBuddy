import { baseApi } from '../../../app/api';
import type { ApiResponse } from '../../../shared/types/api.types';

export interface DashboardStats {
  totalTenants: number;
  activeTenants: number;
  totalUsers: number;
  activeSubscriptions: number;
}

const platformApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getDashboardStats: builder.query<ApiResponse<DashboardStats>, void>({
      query: () => '/v1/admin/dashboard',
      providesTags: ['Tenant', 'Subscription'],
    }),
  }),
});

export const { useGetDashboardStatsQuery } = platformApi;
