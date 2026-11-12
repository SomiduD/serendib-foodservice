import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { api, getStoredToken, setStoredToken } from '../api/client';
import type { AuthResponse, UserProfile } from '../types/api';

interface AuthContextValue {
  user: UserProfile | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  registerRestaurant: (payload: {
    email: string;
    password: string;
    fullName: string;
    restaurantName: string;
    restaurantCity: string;
  }) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      setLoading(false);
      return;
    }
    api
      .me()
      .then(setUser)
      .catch(() => {
        setStoredToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const handleAuthSuccess = (res: AuthResponse) => {
    setStoredToken(res.accessToken);
    setUser(res.user);
  };

  const login = async (email: string, password: string) => {
    const res = await api.login(email, password);
    handleAuthSuccess(res);
  };

  const registerRestaurant = async (payload: {
    email: string;
    password: string;
    fullName: string;
    restaurantName: string;
    restaurantCity: string;
  }) => {
    const res = await api.registerRestaurant(payload);
    handleAuthSuccess(res);
  };

  const logout = () => {
    setStoredToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, registerRestaurant, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
