export interface UserRegisterRequest {
  email: string;
  password?: string;
  fullName: string;
}

export interface UserLoginRequest {
  email: string;
  password?: string;
}

export interface TokenRefreshRequest {
  refreshToken: string;
}

export interface UserResponse {
  id: string;
  email: string;
  fullName: string;
  avatarUrl?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserResponse;
}

