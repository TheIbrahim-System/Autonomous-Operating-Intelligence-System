// frontend/hooks/useAuth.tsx
import React, { createContext, useContext, useEffect, useState, ReactNode, useCallback } from 'react';
import { useRouter } from 'next/router';
import { login as apiLogin, register as apiRegister, refreshToken as apiRefreshToken, logout as apiLogout, fetchUserProfile } from '../services/auth';
import { User, AuthResponse, LoginCredentials, RegisterCredentials } from '../types/auth';
import { setCookie, getCookie, deleteCookie } from 'cookies-next'; // For secure cookie handling

interface AuthContextType {
  user: User | null;
  accessToken: string | null;
  refreshToken: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (credentials: LoginCredentials) => Promise<void>;
  register: (credentials: RegisterCredentials) => Promise<void>;
  logout: () => Promise<void>;
  refreshAccessToken: () => Promise<boolean>;
  hasRole: (role: string) => boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

interface AuthProviderProps {
  children: ReactNode;
}

export const AuthProvider = ({ children }: AuthProviderProps) => {
  const [user, setUser] = useState<User | null>(null);
  const [accessToken, setAccessToken] = useState<string | null>(null);
  const [refreshToken, setRefreshToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const router = useRouter();

  const saveAuthData = useCallback((data: AuthResponse) => {
    setAccessToken(data.accessToken);
    setRefreshToken(data.refreshToken);
    setUser(data.user);
    setCookie('accessToken', data.accessToken, { maxAge: 60 * 15 }); // e.g., 15 mins
    setCookie('refreshToken', data.refreshToken, { maxAge: 60 * 60 * 24 * 7 }); // e.g., 7 days
  }, []);

  const clearAuthData = useCallback(() => {
    setAccessToken(null);
    setRefreshToken(null);
    setUser(null);
    deleteCookie('accessToken');
    deleteCookie('refreshToken');
  }, []);

  const refreshAccessToken = useCallback(async (): Promise<boolean> => {
    const currentRefreshToken = getCookie('refreshToken');
    if (!currentRefreshToken) {
      clearAuthData();
      return false;
    }

    try {
      const data = await apiRefreshToken(currentRefreshToken.toString());
      setAccessToken(data.accessToken);
      setCookie('accessToken', data.accessToken, { maxAge: 60 * 15 });
      return true;
    } catch (error) {
      console.error('Failed to refresh token:', error);
      clearAuthData();
      return false;
    }
  }, [clearAuthData]);

  const loadUser = useCallback(async (token: string) => {
    try {
      const userData = await fetchUserProfile(token);
      setUser(userData);
    } catch (error) {
      console.error('Failed to fetch user profile:', error);
      clearAuthData();
    } finally {
      setIsLoading(false);
    }
  }, [clearAuthData]);

  useEffect(() => {
    const storedAccessToken = getCookie('accessToken');
    const storedRefreshToken = getCookie('refreshToken');

    if (storedAccessToken) {
      setAccessToken(storedAccessToken.toString());
      loadUser(storedAccessToken.toString());
    } else if (storedRefreshToken) {
      // Try to refresh if only refresh token is present
      refreshAccessToken().then(refreshed => {
        if (!refreshed) {
          setIsLoading(false);
        }
      });
    } else {
      setIsLoading(false);
    }
  }, [loadUser, refreshAccessToken]);

  const login = async (credentials: LoginCredentials) => {
    setIsLoading(true);
    try {
      const data = await apiLogin(credentials);
      saveAuthData(data);
      router.push('/dashboard'); // Redirect to a protected route
    } catch (error) {
      console.error('Login failed:', error);
      clearAuthData();
      throw error;
    } finally {
      setIsLoading(false);
    }
  };

  const register = async (credentials: RegisterCredentials) => {
    setIsLoading(true);
    try {
      const data = await apiRegister(credentials);
      saveAuthData(data);
      router.push('/dashboard'); // Redirect to a protected route
    } catch (error) {
      console.error('Registration failed:', error);
      clearAuthData();
      throw error;
    } finally {
      setIsLoading(false);
    }
  };

  const logout = async () => {
    setIsLoading(true);
    try {
      if (accessToken) {
        await apiLogout(accessToken);
      }
    } catch (error) {
      console.error('Logout API call failed (tokens cleared locally anyway):', error);
    } finally {
      clearAuthData();
      setIsLoading(false);
      router.push('/login'); // Redirect to login page
    }
  };

  const hasRole = useCallback((role: string): boolean => {
    return user?.roles?.includes(role) || false;
  }, [user]);

  const value = {
    user,
    accessToken,
    refreshToken,
    isAuthenticated: !!user && !!accessToken,
    isLoading,
    login,
    register,
    logout,
    refreshAccessToken,
    hasRole,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

// Component to protect routes
export const withAuth = (WrappedComponent: React.ComponentType) => {
  const Wrapper = (props: any) => {
    const { isAuthenticated, isLoading } = useAuth();
    const router = useRouter();

    useEffect(() => {
      if (!isLoading && !isAuthenticated) {
        router.replace('/login');
      }
    }, [isAuthenticated, isLoading, router]);

    if (isLoading || !isAuthenticated) {
      // You can render a loading spinner or a blank page here
      return <div>Loading authentication...</div>;
    }

    return <WrappedComponent {...props} />;
  };
  return Wrapper;
};

// Component to protect routes based on roles
export const withRole = (WrappedComponent: React.ComponentType, allowedRoles: string[]) => {
  const Wrapper = (props: any) => {
    const { user, isAuthenticated, isLoading, hasRole } = useAuth();
    const router = useRouter();

    useEffect(() => {
      if (!isLoading && (!isAuthenticated || (user && !allowedRoles.some(role => hasRole(role))))) {
        router.replace('/unauthorized'); // Or redirect to login with an error message
      }
    }, [isAuthenticated, isLoading, user, hasRole, allowedRoles, router]);

    if (isLoading || !isAuthenticated || (user && !allowedRoles.some(role => hasRole(role)))) {
      return <div>Checking permissions...</div>;
    }

    return <WrappedComponent {...props} />;
  };
  return Wrapper;
};
