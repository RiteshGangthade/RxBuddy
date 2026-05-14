import { baseApi } from '../../app/api';
import type { ApiResponse, PageResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface Notification {
  id: number;
  type: 'LOW_STOCK' | 'EXPIRY_ALERT' | 'PAYMENT_DUE' | 'SUBSCRIPTION' | 'SYSTEM';
  title: string;
  message: string;
  read: boolean;
  entityType: string | null;
  entityId: number | null;
  createdAt: string;
}

interface GetNotificationsParams {
  page: number;
  size: number;
}

/* ── API ── */

const notificationApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getNotifications: builder.query<ApiResponse<PageResponse<Notification>>, GetNotificationsParams>({
      query: ({ page, size }) => `/v1/notifications?page=${page}&size=${size}`,
      providesTags: [{ type: 'Notification', id: 'LIST' }],
    }),

    getUnreadCount: builder.query<ApiResponse<number>, void>({
      query: () => '/v1/notifications/unread-count',
      providesTags: [{ type: 'Notification', id: 'COUNT' }],
    }),

    markAsRead: builder.mutation<ApiResponse<void>, number>({
      query: (id) => ({ url: `/v1/notifications/${id}/read`, method: 'POST' }),
      invalidatesTags: [
        { type: 'Notification', id: 'LIST' },
        { type: 'Notification', id: 'COUNT' },
      ],
    }),

    markAllAsRead: builder.mutation<ApiResponse<void>, void>({
      query: () => ({ url: '/v1/notifications/read-all', method: 'POST' }),
      invalidatesTags: [
        { type: 'Notification', id: 'LIST' },
        { type: 'Notification', id: 'COUNT' },
      ],
    }),
  }),
});

export const {
  useGetNotificationsQuery,
  useGetUnreadCountQuery,
  useMarkAsReadMutation,
  useMarkAllAsReadMutation,
} = notificationApi;
