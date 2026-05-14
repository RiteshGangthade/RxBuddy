import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react';
import { API_BASE_URL } from '../shared/utils/constants';
import { getAccessToken } from '../shared/utils/storage';

export const baseApi = createApi({
  reducerPath: 'api',
  baseQuery: fetchBaseQuery({
    baseUrl: API_BASE_URL,
    prepareHeaders: (headers) => {
      const token = getAccessToken();
      if (token) {
        headers.set('Authorization', `Bearer ${token}`);
      }
      return headers;
    },
  }),
  tagTypes: [
    'Tenant',
    'Plan',
    'Subscription',
    'User',
    'Product',
    'Category',
    'Customer',
    'Doctor',
    'DoctorCommission',
    'Supplier',
    'Bill',
    'Stock',
    'Wallet',
    'WalletTransaction',
    'LoyaltyConfig',
    'Return',
    'CreditNote',
    'Report',
    'Notification',
    'Store',
    'Config',
    'TaxConfig',
    'Theme',
    'DiscountConfig',
  ],
  endpoints: () => ({}),
});
