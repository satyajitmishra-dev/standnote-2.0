import { createSlice, createAsyncThunk, PayloadAction } from '@reduxjs/toolkit';
import { User, LoginRequest, RegisterRequest, OrganizationMembership, Role, AuthBootstrapStatus } from '../../../types/auth';
import { authService } from '../services/authService';

interface AuthState {
  user: User | null;
  status: AuthBootstrapStatus;
  organizations: OrganizationMembership[];
  activeOrgId: string;
  isSwitchingRole: boolean;
  error: string | null;
}

const initialState: AuthState = {
  user: null,
  status: typeof window !== 'undefined' && localStorage.getItem('standnote_token') ? 'INITIALIZING' : 'UNAUTHENTICATED',
  organizations: [],
  activeOrgId: typeof window !== 'undefined' ? localStorage.getItem('standnote_active_org') || '' : '',
  isSwitchingRole: false,
  error: null,
};

export interface AuthErrorPayload {
  message: string;
  statusCode?: number;
  errorCode?: string;
  fieldErrors?: Record<string, string>;
  isNetworkError?: boolean;
}

export const bootstrapAuthSession = createAsyncThunk('auth/bootstrapSession', async (_, { rejectWithValue }) => {
  try {
    const token = typeof window !== 'undefined' ? localStorage.getItem('standnote_token') : null;
    if (!token) {
      return rejectWithValue('No active session token');
    }
    return await authService.getCurrentUser();
  } catch (err: any) {
    return rejectWithValue(err.message || 'No valid session');
  }
});

export const loginUser = createAsyncThunk('auth/loginUser', async (payload: LoginRequest, { rejectWithValue }) => {
  try {
    return await authService.login(payload);
  } catch (err: any) {
    const errorPayload: AuthErrorPayload = {
      message: err.message || 'Login failed',
      statusCode: err.statusCode,
      errorCode: err.errorCode,
      fieldErrors: err.fieldErrors,
      isNetworkError: err.isNetworkError,
    };
    return rejectWithValue(errorPayload);
  }
});

export const registerUser = createAsyncThunk('auth/registerUser', async (payload: RegisterRequest, { rejectWithValue }) => {
  try {
    return await authService.register(payload);
  } catch (err: any) {
    const errorPayload: AuthErrorPayload = {
      message: err.message || 'Registration failed',
      statusCode: err.statusCode,
      errorCode: err.errorCode,
      fieldErrors: err.fieldErrors,
      isNetworkError: err.isNetworkError,
    };
    return rejectWithValue(errorPayload);
  }
});

export const switchRoleBackend = createAsyncThunk('auth/switchRoleBackend', async (targetRole: Role, { rejectWithValue }) => {
  try {
    return await authService.switchRole(targetRole);
  } catch (err: any) {
    return rejectWithValue(err.message || 'Backend role switch failed');
  }
});

export const switchOrganizationBackend = createAsyncThunk('auth/switchOrganizationBackend', async (orgId: string, { rejectWithValue }) => {
  try {
    return await authService.switchOrganization(orgId);
  } catch (err: any) {
    return rejectWithValue(err.message || 'Backend tenant switch failed');
  }
});

export const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    logout(state) {
      authService.logout();
      state.user = null;
      state.status = 'UNAUTHENTICATED';
      state.organizations = [];
      state.error = null;
    },
    clearAuthError(state) {
      state.error = null;
    },
    // Optimistic / local org selection updater
    switchOrganization(state, action: PayloadAction<string>) {
      state.activeOrgId = action.payload;
      const targetOrg = state.organizations.find((o) => o.id === action.payload);
      if (targetOrg && state.user) {
        state.user.organization = targetOrg.name;
        state.user.organizationId = targetOrg.id;
        state.user.role = targetOrg.role;
      }
    },
    switchRole(state, action: PayloadAction<Role>) {
      // Temporary optimistic placeholder while switchRoleBackend executes
      if (state.user) {
        state.user.role = action.payload;
      }
    },
  },
  extraReducers: (builder) => {
    builder
      // bootstrapAuthSession
      .addCase(bootstrapAuthSession.pending, (state) => {
        // Only set status to INITIALIZING if user is not already authenticated
        if (!state.user) {
          state.status = 'INITIALIZING';
        }
      })
      .addCase(bootstrapAuthSession.fulfilled, (state, action) => {
        state.status = 'AUTHENTICATED';
        state.user = action.payload.user;
        state.organizations = action.payload.organizations || [];
        state.activeOrgId = action.payload.user?.organizationId || state.activeOrgId || (action.payload.organizations?.[0]?.id ?? '');
        state.error = null;
      })
      .addCase(bootstrapAuthSession.rejected, (state) => {
        state.status = 'UNAUTHENTICATED';
        state.user = null;
        state.organizations = [];
      })
      // loginUser
      .addCase(loginUser.pending, (state) => {
        state.error = null;
      })
      .addCase(loginUser.fulfilled, (state, action) => {
        state.status = 'AUTHENTICATED';
        state.user = action.payload.user;
        state.organizations = action.payload.organizations || [];
        state.activeOrgId = action.payload.user?.organizationId || (action.payload.organizations?.[0]?.id ?? '');
        state.error = null;
      })
      .addCase(loginUser.rejected, (state, action) => {
        state.status = 'UNAUTHENTICATED';
        const payload = action.payload as AuthErrorPayload | string | undefined;
        state.error = typeof payload === 'string' ? payload : (payload?.message || 'Login failed');
      })
      // registerUser
      .addCase(registerUser.pending, (state) => {
        state.error = null;
      })
      .addCase(registerUser.fulfilled, (state) => {
        state.status = 'UNAUTHENTICATED';
        state.error = null;
      })
      .addCase(registerUser.rejected, (state, action) => {
        const payload = action.payload as AuthErrorPayload | string | undefined;
        state.error = typeof payload === 'string' ? payload : (payload?.message || 'Registration failed');
      })
      // switchRoleBackend
      .addCase(switchRoleBackend.pending, (state) => {
        state.isSwitchingRole = true;
        state.error = null;
      })
      .addCase(switchRoleBackend.fulfilled, (state, action) => {
        state.isSwitchingRole = false;
        state.user = action.payload.user;
        state.organizations = action.payload.organizations || state.organizations;
        state.error = null;
      })
      .addCase(switchRoleBackend.rejected, (state, action) => {
        state.isSwitchingRole = false;
        state.error = action.payload as string;
      })
      // switchOrganizationBackend
      .addCase(switchOrganizationBackend.fulfilled, (state, action) => {
        state.user = action.payload.user;
        state.activeOrgId = action.payload.user.organizationId;
        state.organizations = action.payload.organizations || state.organizations;
      });
  },
});

export const { logout, clearAuthError, switchOrganization, switchRole } = authSlice.actions;
export default authSlice.reducer;
