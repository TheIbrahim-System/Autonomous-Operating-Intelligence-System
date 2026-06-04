// frontend/types/auth.d.ts

export interface User {
  id: string;
  username: string;
  email: string;
  roles: string[];
  // Add any other user-related fields here
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: User;
}

export interface LoginCredentials {
  username?: string;
  email?: string;
  password: string;
}

export interface RegisterCredentials extends LoginCredentials {
  name: string;  // Changed from 'username' to 'name' to match backend DTO
  email: string;
  // Add any other registration-specific fields here
}
