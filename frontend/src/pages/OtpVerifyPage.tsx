import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { LayoutShell } from '../components/LayoutShell';
import { StepProgress } from '../components/StepProgress';
import { apiFetch, ApiError } from '../lib/api';
import { StudentProfile, useAuth } from '../context/AuthContext';

interface OtpVerifyResponse {
  accessToken: string;
  refreshToken: string;
  expiresInSeconds: number;
  student: StudentProfile;
}

export function OtpVerifyPage() {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const location = useLocation();
  const { setAuthenticatedSession } = useAuth();
  const navState = (location.state as { email?: string; justRegistered?: boolean } | null) || {};

  const [email, setEmail] = useState(navState.email || '');
  const [otp, setOtp] = useState('');
  const [infoMessage, setInfoMessage] = useState<string | null>(navState.justRegistered ? t('otp.sentSuccess') : null);
  const [error, setError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const [verifying, setVerifying] = useState(false);

  const handleSendOtp = async () => {
    setError(null);
    setInfoMessage(null);
    setSending(true);
    try {
      await apiFetch('/auth/otp/request', {
        method: 'POST',
        body: JSON.stringify({ email: email.trim(), language: i18n.language === 'hi' ? 'HI' : 'EN' }),
      });
      setInfoMessage(t('otp.sentSuccess'));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    } finally {
      setSending(false);
    }
  };

  const handleVerify = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!/^[0-9]{6}$/.test(otp.trim())) {
      setError(t('errors.invalidOtp'));
      return;
    }
    setVerifying(true);
    try {
      const res = await apiFetch<OtpVerifyResponse>('/auth/otp/verify', {
        method: 'POST',
        body: JSON.stringify({ email: email.trim(), otp: otp.trim() }),
      });
      setAuthenticatedSession(res.accessToken, res.refreshToken, res.student);
      navigate('/tests', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    } finally {
      setVerifying(false);
    }
  };

  return (
    <LayoutShell>
      <StepProgress currentStep={2} />
      <div className="mx-auto max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <h1 className="text-xl font-bold text-slate-900">{t('otp.title')}</h1>
        <p className="mt-1 text-sm text-slate-600">{t('otp.subtitle')}</p>

        {infoMessage && (
          <div className="mt-4 rounded-xl border border-teal-200 bg-teal-50 p-3 text-sm text-teal-800">
            {infoMessage}
          </div>
        )}
        {error && (
          <div role="alert" className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700">
            {error}
          </div>
        )}

        <form onSubmit={handleVerify} className="mt-5 space-y-4">
          <div>
            <label className="block text-sm font-medium text-slate-700">
              {t('otp.emailLabel')}
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </label>
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700">
              {t('otp.codeLabel')}
              <input
                type="text"
                inputMode="numeric"
                maxLength={6}
                placeholder="123456"
                value={otp}
                onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-center text-xl font-bold tracking-[0.4em] focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </label>
          </div>

          <div className="flex flex-col gap-3 sm:flex-row">
            <button
              type="submit"
              disabled={verifying}
              className="flex-1 min-h-[44px] rounded-xl bg-brand px-5 py-3 text-base font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
            >
              {verifying ? t('otp.verifying') : t('otp.verifyCta')}
            </button>
            <button
              type="button"
              disabled={sending || !email.trim()}
              onClick={handleSendOtp}
              className="min-h-[44px] rounded-xl border border-slate-300 bg-white px-4 py-3 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              {sending ? t('otp.sending') : t('otp.sendCode')}
            </button>
          </div>
        </form>

        <div className="mt-6 text-center">
          <Link to="/register" className="text-sm font-medium text-brand hover:underline">
            {t('otp.backToRegister')}
          </Link>
        </div>
      </div>
    </LayoutShell>
  );
}

