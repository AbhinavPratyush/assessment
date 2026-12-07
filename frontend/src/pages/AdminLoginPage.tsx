import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Shield } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';
import { apiFetch, ApiError } from '../lib/api';

export const ADMIN_TOKEN_KEY = 'assessment_admin_token';
export const ADMIN_USER_KEY = 'assessment_admin_user';

export interface AdminUserInfo {
  id: number;
  email: string;
  fullName: string;
  role: 'ROLE_ADMIN' | 'ROLE_SCHOOL_COUNSELLOR';
  schoolId: number | null;
  schoolName: string | null;
}

export function AdminLoginPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const res = await apiFetch<{ accessToken: string; user: AdminUserInfo }>('/admin/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email: email.trim(), password }),
      });
      localStorage.setItem(ADMIN_TOKEN_KEY, res.accessToken);
      localStorage.setItem(ADMIN_USER_KEY, JSON.stringify(res.user));
      navigate('/admin', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <LayoutShell>
      <div className="mx-auto max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-2 text-brand">
          <Shield className="h-6 w-6" />
          <h1 className="text-xl font-bold text-slate-900">{t('admin.loginTitle')}</h1>
        </div>

        {error && (
          <div role="alert" className="mt-4 rounded-xl bg-red-50 p-3 text-sm text-red-700">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <label className="block text-sm font-medium text-slate-700">
            {t('admin.email')}
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base"
            />
          </label>
          <label className="block text-sm font-medium text-slate-700">
            {t('admin.password')}
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base"
            />
          </label>
          <button
            type="submit"
            disabled={submitting}
            className="min-h-[44px] w-full rounded-xl bg-brand px-5 py-3 text-base font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
          >
            {t('admin.signIn')}
          </button>
        </form>
      </div>
    </LayoutShell>
  );
}

