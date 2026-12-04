import React, { createContext, useContext, useState, useEffect } from 'react';
import { api, tokenStorage } from '../api/client';
import type { LoginRequest, RegisterRequest, ProfileResponse } from '../types';

interface AuthUser {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
}

interface AuthContextType {
  user: AuthUser | null;
  profile: ProfileResponse | null;
  isAdmin: boolean;
  isAuthenticated: boolean;
  isLoading: boolean;
  isAuthModalOpen: boolean;
  authModalTab: 'login' | 'register';
  openAuthModal: (tab?: 'login' | 'register') => void;
  closeAuthModal: () => void;
  login: (data: LoginRequest) => Promise<void>;
  register: (data: RegisterRequest) => Promise<void>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

// The role claim is used only to hide/guard UI routes. The API remains the
// authorization authority and rejects unauthorized requests independently.
const tokenHasAdminRole = (token: string): boolean => {
  try {
    const encodedPayload = token.split('.')[1];
    if (!encodedPayload) return false;

    const base64 = encodedPayload.replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=');
    const bytes = Uint8Array.from(atob(padded), (character) => character.charCodeAt(0));
    const claims = JSON.parse(new TextDecoder().decode(bytes)) as { roles?: unknown; role?: unknown };
    const roles = Array.isArray(claims.roles) ? claims.roles : [claims.role];
    return roles.some((role) => role === 'ROLE_ADMIN' || role === 'ADMIN');
  } catch {
    return false;
  }
};

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [profile, setProfile] = useState<ProfileResponse | null>(null);
  const [isAdmin, setIsAdmin] = useState(false);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isAuthModalOpen, setIsAuthModalOpen] = useState<boolean>(false);
  const [authModalTab, setAuthModalTab] = useState<'login' | 'register'>('login');

  const openAuthModal = (tab: 'login' | 'register' = 'login') => {
    setAuthModalTab(tab);
    setIsAuthModalOpen(true);
  };

  const closeAuthModal = () => {
    setIsAuthModalOpen(false);
  };

  const refreshProfile = async () => {
    const token = tokenStorage.getAccessToken();
    if (!token) {
      setUser(null);
      setProfile(null);
      setIsAdmin(false);
      return;
    }
    setIsAdmin(tokenHasAdminRole(token));
    try {
      const prof = await api.profile.get();
      setProfile(prof);
      setUser({
        id: prof.id,
        email: prof.email,
        firstName: prof.firstName,
        lastName: prof.lastName,
      });
    } catch {
      // If token expired or failed, fallback to local storage if available
      const stored = tokenStorage.getUser();
      if (stored) setUser(stored);
      setIsAdmin(false);
    }
  };

  useEffect(() => {
    const storedUser = tokenStorage.getUser();
    if (storedUser) {
      setUser(storedUser);
      refreshProfile().finally(() => setIsLoading(false));
    } else {
      setIsLoading(false);
    }
  }, []);

  const login = async (data: LoginRequest) => {
    const res = await api.auth.login(data);
    setUser({
      id: res.userId,
      email: res.email,
      firstName: res.firstName,
      lastName: res.lastName,
    });
    closeAuthModal();
    await refreshProfile();
  };

  const register = async (data: RegisterRequest) => {
    const res = await api.auth.register(data);
    setUser({
      id: res.userId,
      email: res.email,
      firstName: res.firstName,
      lastName: res.lastName,
    });
    closeAuthModal();
    await refreshProfile();
  };

  const logout = async () => {
    try {
      await api.auth.logout();
    } catch {
      tokenStorage.clear();
    } finally {
      setUser(null);
      setProfile(null);
      setIsAdmin(false);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        profile,
        isAdmin,
        isAuthenticated: !!user,
        isLoading,
        isAuthModalOpen,
        authModalTab,
        openAuthModal,
        closeAuthModal,
        login,
        register,
        logout,
        refreshProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
};
