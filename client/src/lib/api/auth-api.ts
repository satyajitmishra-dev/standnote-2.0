import { axiosInstance } from '../../services/api/axiosInstance';
import { ENDPOINTS } from '../../services/api/endpoints';
import {
  UserRegisterRequest,
  UserLoginRequest,
  TokenRefreshRequest,
  UserResponse,
  AuthResponse,
} from '../../types/api';

export interface RegisterVerificationResponse {
  success: boolean;
  message: string;
  data: {
    email: string;
    emailVerified: boolean;
    verificationRequired: boolean;
    verificationChallengeId: string;
    emailStatus: string;
    resendAvailableInSeconds: number;
  };
}

export interface VerificationResultResponse {
  success: boolean;
  message: string;
  data: {
    emailVerified: boolean;
    loginRequired: boolean;
  };
}

export const authApi = {
  async register(data: UserRegisterRequest): Promise<RegisterVerificationResponse> {
    const res = await axiosInstance.post<RegisterVerificationResponse>(ENDPOINTS.AUTH.REGISTER, data);
    return res.data;
  },

  async login(data: UserLoginRequest): Promise<AuthResponse> {
    const res = await axiosInstance.post<AuthResponse>(ENDPOINTS.AUTH.LOGIN, data);
    return res.data;
  },

  async refresh(data: TokenRefreshRequest): Promise<AuthResponse> {
    const res = await axiosInstance.post<AuthResponse>(ENDPOINTS.AUTH.REFRESH, data);
    return res.data;
  },

  async logout(refreshToken: string): Promise<{ message: string }> {
    const res = await axiosInstance.post<{ message: string }>(ENDPOINTS.AUTH.LOGOUT, {
      refreshToken,
    });
    return res.data;
  },

  async getCurrentUser(): Promise<UserResponse> {
    const res = await axiosInstance.get<UserResponse>(ENDPOINTS.AUTH.ME);
    return res.data;
  },

  async verifyOtp(challengeId: string, otp: string): Promise<VerificationResultResponse> {
    const res = await axiosInstance.post<VerificationResultResponse>(ENDPOINTS.AUTH.VERIFY_OTP, {
      challengeId,
      otp,
    });
    return res.data;
  },

  async verifyLink(token: string): Promise<VerificationResultResponse> {
    const res = await axiosInstance.post<VerificationResultResponse>(ENDPOINTS.AUTH.VERIFY_LINK, {
      token,
    });
    return res.data;
  },

  async resendVerification(email: string): Promise<{ success: boolean; message: string }> {
    const res = await axiosInstance.post<{ success: boolean; message: string }>(
      ENDPOINTS.AUTH.RESEND_VERIFICATION,
      { email }
    );
    return res.data;
  },
};
