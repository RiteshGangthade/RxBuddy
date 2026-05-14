import { baseApi } from '../../../app/api';
import type { ApiResponse } from '../../../shared/types/api.types';

export interface PlanFeature {
  id: number;
  code: string;
  name: string;
  module: string;
  description: string;
  isAddon: boolean;
}

export interface Plan {
  id: number;
  name: string;
  code: string;
  description: string | null;
  priceMonthly: number;
  priceYearly: number;
  maxUsers: number;
  maxProducts: number;
  maxCustomers: number;
  maxStores: number;
  trialDays: number;
  features: PlanFeature[];
  isActive: boolean;
  createdAt: string;
}

export interface CreatePlanRequest {
  name: string;
  code: string;
  description?: string;
  priceMonthly: number;
  priceYearly: number;
  maxUsers: number;
  maxProducts: number;
  maxCustomers: number;
  maxStores: number;
  trialDays: number;
  featureIds: number[];
}

export interface UpdatePlanRequest extends Partial<CreatePlanRequest> {}

const planApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getPlans: builder.query<ApiResponse<Plan[]>, void>({
      query: () => '/v1/admin/plans',
      providesTags: (result) =>
        result?.data
          ? [
              ...result.data.map(({ id }) => ({ type: 'Plan' as const, id })),
              { type: 'Plan', id: 'LIST' },
            ]
          : [{ type: 'Plan', id: 'LIST' }],
    }),

    getPlanById: builder.query<ApiResponse<Plan>, number>({
      query: (id) => `/v1/admin/plans/${id}`,
      providesTags: (_result, _err, id) => [{ type: 'Plan', id }],
    }),

    createPlan: builder.mutation<ApiResponse<Plan>, CreatePlanRequest>({
      query: (body) => ({
        url: '/v1/admin/plans',
        method: 'POST',
        body,
      }),
      invalidatesTags: [{ type: 'Plan', id: 'LIST' }],
    }),

    updatePlan: builder.mutation<ApiResponse<Plan>, { id: number; data: UpdatePlanRequest }>({
      query: ({ id, data }) => ({
        url: `/v1/admin/plans/${id}`,
        method: 'PUT',
        body: data,
      }),
      invalidatesTags: (_result, _err, { id }) => [
        { type: 'Plan', id },
        { type: 'Plan', id: 'LIST' },
      ],
    }),

    togglePlanActive: builder.mutation<ApiResponse<Plan>, number>({
      query: (id) => ({
        url: `/v1/admin/plans/${id}/toggle-active`,
        method: 'PATCH',
      }),
      invalidatesTags: (_result, _err, id) => [
        { type: 'Plan', id },
        { type: 'Plan', id: 'LIST' },
      ],
    }),

    getFeatures: builder.query<ApiResponse<PlanFeature[]>, void>({
      query: () => '/v1/admin/plans/features',
    }),
  }),
});

export const {
  useGetPlansQuery,
  useGetPlanByIdQuery,
  useCreatePlanMutation,
  useUpdatePlanMutation,
  useTogglePlanActiveMutation,
  useGetFeaturesQuery,
} = planApi;
