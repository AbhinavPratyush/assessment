import React, { createContext, useContext, useEffect, useState } from 'react';
import { apiFetch, clearSessionTokens, getAccessToken, setSessionTokens } from '../lib/api';

export interface StudentProfile {
  id: number;
  fullName: string;
  classLevel: number;
  stream: string | null;
  section: string;
  rollNo: string;
  schoolName: string;
  board: string;
  preferredLanguage: string;
  classGroupCode: string;
  emailVerified: boolean;
}

interface AuthContextValue {
  student: StudentProfile | null;
  loading: boolean;
  setAuthenticatedSession: (accessToken: string, refreshToken: string, profile: StudentProfile) => void;
  signOut: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [student, setStudent] = useState<StudentProfile | null>(null);
  const [loading, setLoading] = useState<boolean>(Boolean(getAccessToken()));

  useEffect(() => {
    const token = getAccessToken();
    if (!token) {
      setLoading(false);
      return;
    }
    apiFetch<StudentProfile>('/students/me', {}, true)
      .then((profile) => setStudent(profile))
      .catch(() => {
        clearSessionTokens();
        setStudent(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const setAuthenticatedSession = (accessToken: string, refreshToken: string, profile: StudentProfile) => {
    setSessionTokens(accessToken, refreshToken);
    setStudent(profile);
  };

  const signOut = () => {
    clearSessionTokens();
    setStudent(null);
  };

  return (
    <AuthContext.Provider value={{ student, loading, setAuthenticatedSession, signOut }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}

