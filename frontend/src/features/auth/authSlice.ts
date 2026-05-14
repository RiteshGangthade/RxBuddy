import { createSlice, createAsyncThunk, type PayloadAction } from '@reduxjs/toolkit';
import axios from 'axios';
import { API_BASE_URL } from '../../shared/utils/constants';
import {
  getAccessToken,
  getRefreshToken,
  getUser,
  setAccessToken,
  setRefreshToken,
  setUser,
  clearAll,
} from '../../shared/utils/storage';
import type { ApiResponse } from '../../shared/types/api.types';

/* ── Types ── */

export interface UserInfo {
  id: number;
  name: string;
  phone: string;
  email: string | null;
  role: string;
  tenantId: number | null;
  storeId: number | null;
  tenantName: string | null;
}

export interface TenantInfo {
  tenantId: number;
  tenantName: string;
  role: string;
  storeId: number | null;
}

interface LoginRequest {
  phone: string;
  password: string;
}

interface SignupRequest {
  name: string;
  phone: string;
  email?: string;
  password: string;
  storeName: string;
  planCode?: string;
}

interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  user: UserInfo;
  tenants?: TenantInfo[];
  requiresTenantSelection?: boolean;
}

interface SelectTenantRequest {
  tenantId: number;
}

interface AuthState {
  user: UserInfo | null;
  accessToken: string | null;
  refreshToken: string | null;
  isAuthenticated: boolean;
  loading: boolean;
  error: string | null;
  requiresTenantSelection: boolean;
  tenants: TenantInfo[];
}

/* ── Hydrate from localStorage ── */

const storedToken = getAccessToken();
const storedRefresh = getRefreshToken();
const storedUser = getUser<UserInfo>();

const initialState: AuthState = {
  user: storedUser,
  accessToken: storedToken,
  refreshToken: storedRefresh,
  isAuthenticated: !!storedToken && !!storedUser,
  loading: false,
  error: null,
  requiresTenantSelection: false,
  tenants: [],
};

/* ── Async Thunks ── */

export const login = createAsyncThunk<LoginResponse, LoginRequest, { rejectValue: string }>(
  'auth/login',
  async (credentials, { rejectWithValue }) => {
    try {
      const response = await axios.post<ApiResponse<LoginResponse>>(
        `${API_BASE_URL}/v1/auth/login`,
        credentials
      );
      return response.data.data;
    } catch (err) {
      if (axios.isAxiosError(err) && err.response?.data?.message) {
        return rejectWithValue(err.response.data.message);
      }
      return rejectWithValue('Login failed. Please try again.');
    }
  }
);

export const signup = createAsyncThunk<LoginResponse, SignupRequest, { rejectValue: string }>(
  'auth/signup',
  async (data, { rejectWithValue }) => {
    try {
      const response = await axios.post<ApiResponse<LoginResponse>>(
        `${API_BASE_URL}/v1/auth/signup`,
        data
      );
      return response.data.data;
    } catch (err) {
      if (axios.isAxiosError(err) && err.response?.data?.message) {
        return rejectWithValue(err.response.data.message);
      }
      return rejectWithValue('Signup failed. Please try again.');
    }
  }
);

export const refreshTokenThunk = createAsyncThunk<
  { accessToken: string; refreshToken: string },
  void,
  { rejectValue: string }
>('auth/refreshToken', async (_, { rejectWithValue }) => {
  try {
    const currentRefresh = getRefreshToken();
    if (!currentRefresh) return rejectWithValue('No refresh token');

    const response = await axios.post<
      ApiResponse<{ accessToken: string; refreshToken: string }>
    >(`${API_BASE_URL}/v1/auth/refresh`, { refreshToken: currentRefresh });

    return response.data.data;
  } catch (err) {
    if (axios.isAxiosError(err) && err.response?.data?.message) {
      return rejectWithValue(err.response.data.message);
    }
    return rejectWithValue('Session expired. Please login again.');
  }
});

export const selectTenant = createAsyncThunk<
  LoginResponse,
  SelectTenantRequest,
  { rejectValue: string }
>('auth/selectTenant', async ({ tenantId }, { rejectWithValue }) => {
  try {
    const token = getAccessToken();
    const response = await axios.post<ApiResponse<LoginResponse>>(
      `${API_BASE_URL}/v1/auth/select-tenant`,
      { tenantId },
      { headers: { Authorization: `Bearer ${token}` } }
    );
    return response.data.data;
  } catch (err) {
    if (axios.isAxiosError(err) && err.response?.data?.message) {
      return rejectWithValue(err.response.data.message);
    }
    return rejectWithValue('Failed to select tenant.');
  }
});

/* ── Slice ── */

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    clearError(state) {
      state.error = null;
    },
    logout(state) {
      state.user = null;
      state.accessToken = null;
      state.refreshToken = null;
      state.isAuthenticated = false;
      state.requiresTenantSelection = false;
      state.tenants = [];
      state.error = null;
      clearAll();
    },
    setTenantSelection(state, action: PayloadAction<{ tenants: TenantInfo[] }>) {
      state.requiresTenantSelection = true;
      state.tenants = action.payload.tenants;
    },
  },
  extraReducers: (builder) => {
    /* Login */
    builder.addCase(login.pending, (state) => {
      state.loading = true;
      state.error = null;
    });
    builder.addCase(login.fulfilled, (state, action) => {
      state.loading = false;
      if (action.payload.requiresTenantSelection) {
        state.requiresTenantSelection = true;
        state.tenants = action.payload.tenants ?? [];
        state.accessToken = action.payload.accessToken;
        state.refreshToken = action.payload.refreshToken;
        setAccessToken(action.payload.accessToken);
        setRefreshToken(action.payload.refreshToken);
      } else {
        state.user = action.payload.user;
        state.accessToken = action.payload.accessToken;
        state.refreshToken = action.payload.refreshToken;
        state.isAuthenticated = true;
        state.requiresTenantSelection = false;
        setAccessToken(action.payload.accessToken);
        setRefreshToken(action.payload.refreshToken);
        setUser(action.payload.user);
      }
    });
    builder.addCase(login.rejected, (state, action) => {
      state.loading = false;
      state.error = action.payload ?? 'Login failed';
    });

    /* Signup */
    builder.addCase(signup.pending, (state) => {
      state.loading = true;
      state.error = null;
    });
    builder.addCase(signup.fulfilled, (state, action) => {
      state.loading = false;
      state.user = action.payload.user;
      state.accessToken = action.payload.accessToken;
      state.refreshToken = action.payload.refreshToken;
      state.isAuthenticated = true;
      setAccessToken(action.payload.accessToken);
      setRefreshToken(action.payload.refreshToken);
      setUser(action.payload.user);
    });
    builder.addCase(signup.rejected, (state, action) => {
      state.loading = false;
      state.error = action.payload ?? 'Signup failed';
    });

    /* Refresh Token */
    builder.addCase(refreshTokenThunk.fulfilled, (state, action) => {
      state.accessToken = action.payload.accessToken;
      state.refreshToken = action.payload.refreshToken;
      setAccessToken(action.payload.accessToken);
      setRefreshToken(action.payload.refreshToken);
    });
    builder.addCase(refreshTokenThunk.rejected, (state) => {
      state.user = null;
      state.accessToken = null;
      state.refreshToken = null;
      state.isAuthenticated = false;
      clearAll();
    });

    /* Select Tenant */
    builder.addCase(selectTenant.pending, (state) => {
      state.loading = true;
      state.error = null;
    });
    builder.addCase(selectTenant.fulfilled, (state, action) => {
      state.loading = false;
      state.user = action.payload.user;
      state.accessToken = action.payload.accessToken;
      state.refreshToken = action.payload.refreshToken;
      state.isAuthenticated = true;
      state.requiresTenantSelection = false;
      state.tenants = [];
      setAccessToken(action.payload.accessToken);
      setRefreshToken(action.payload.refreshToken);
      setUser(action.payload.user);
    });
    builder.addCase(selectTenant.rejected, (state, action) => {
      state.loading = false;
      state.error = action.payload ?? 'Tenant selection failed';
    });
  },
});

export const { clearError, logout, setTenantSelection } = authSlice.actions;
export default authSlice.reducer;
