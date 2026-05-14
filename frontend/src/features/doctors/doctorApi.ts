import { baseApi } from '../../app/api';
import type { ApiResponse, PageResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface Doctor {
  id: number;
  name: string;
  phone: string;
  email: string | null;
  specialization: string | null;
  clinicName: string | null;
  registrationNumber: string | null;
  addressLine: string | null;
  city: string | null;
  state: string | null;
  pincode: string | null;
  commissionType: 'PERCENTAGE' | 'FLAT';
  commissionValue: number;
  pendingCommission: number;
  active: boolean;
  createdAt: string;
}

export interface DoctorCommission {
  id: number;
  doctorId: number;
  billId: number;
  billNumber: string;
  billAmount: number;
  commissionAmount: number;
  status: 'PENDING' | 'PAID';
  paidAt: string | null;
  paymentMethod: string | null;
  paymentReference: string | null;
  createdAt: string;
}

export interface CreateDoctorRequest {
  name: string;
  phone: string;
  email?: string;
  specialization?: string;
  clinicName?: string;
  registrationNumber?: string;
  addressLine?: string;
  city?: string;
  state?: string;
  pincode?: string;
  commissionType: string;
  commissionValue: number;
}

export interface UpdateDoctorRequest extends Partial<CreateDoctorRequest> {}

export interface PayCommissionRequest {
  amount: number;
  paymentDate: string;
  paymentMethod: string;
  reference?: string;
}

interface GetDoctorsParams {
  page: number;
  size: number;
}

interface GetCommissionsParams {
  doctorId: number;
  page: number;
  size: number;
}

/* ── API ── */

const doctorApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getDoctors: builder.query<ApiResponse<PageResponse<Doctor>>, GetDoctorsParams>({
      query: ({ page, size }) => `/v1/doctors?page=${page}&size=${size}`,
      providesTags: (result) =>
        result?.data?.content
          ? [
              ...result.data.content.map(({ id }) => ({ type: 'Doctor' as const, id })),
              { type: 'Doctor', id: 'LIST' },
            ]
          : [{ type: 'Doctor', id: 'LIST' }],
    }),

    getActiveDoctors: builder.query<ApiResponse<Doctor[]>, void>({
      query: () => '/v1/doctors/active',
      providesTags: [{ type: 'Doctor', id: 'LIST' }],
    }),

    getDoctorById: builder.query<ApiResponse<Doctor>, number>({
      query: (id) => `/v1/doctors/${id}`,
      providesTags: (_r, _e, id) => [{ type: 'Doctor', id }],
    }),

    createDoctor: builder.mutation<ApiResponse<Doctor>, CreateDoctorRequest>({
      query: (body) => ({ url: '/v1/doctors', method: 'POST', body }),
      invalidatesTags: [{ type: 'Doctor', id: 'LIST' }],
    }),

    updateDoctor: builder.mutation<ApiResponse<Doctor>, { id: number; data: UpdateDoctorRequest }>({
      query: ({ id, data }) => ({ url: `/v1/doctors/${id}`, method: 'PUT', body: data }),
      invalidatesTags: (_r, _e, { id }) => [
        { type: 'Doctor', id },
        { type: 'Doctor', id: 'LIST' },
      ],
    }),

    deleteDoctor: builder.mutation<ApiResponse<void>, number>({
      query: (id) => ({ url: `/v1/doctors/${id}`, method: 'DELETE' }),
      invalidatesTags: [{ type: 'Doctor', id: 'LIST' }],
    }),

    getDoctorCommissions: builder.query<ApiResponse<PageResponse<DoctorCommission>>, GetCommissionsParams>({
      query: ({ doctorId, page, size }) =>
        `/v1/doctors/${doctorId}/commissions?page=${page}&size=${size}`,
      providesTags: (_r, _e, { doctorId }) => [{ type: 'DoctorCommission', id: doctorId }],
    }),

    getPendingCommissions: builder.query<ApiResponse<DoctorCommission[]>, void>({
      query: () => `/v1/doctors/commissions/pending`,
      providesTags: [{ type: 'DoctorCommission', id: 'PENDING' }],
    }),

    payDoctorCommission: builder.mutation<ApiResponse<void>, { doctorId: number; data: PayCommissionRequest }>({
      query: ({ doctorId, data }) => ({
        url: `/v1/doctors/${doctorId}/commissions/pay`,
        method: 'POST',
        body: data,
      }),
      invalidatesTags: (_r, _e, { doctorId }) => [
        { type: 'DoctorCommission', id: doctorId },
        { type: 'Doctor', id: doctorId },
        { type: 'Doctor', id: 'LIST' },
      ],
    }),
  }),
});

export const {
  useGetDoctorsQuery,
  useGetActiveDoctorsQuery,
  useGetDoctorByIdQuery,
  useCreateDoctorMutation,
  useUpdateDoctorMutation,
  useDeleteDoctorMutation,
  useGetDoctorCommissionsQuery,
  useGetPendingCommissionsQuery,
  usePayDoctorCommissionMutation,
} = doctorApi;
