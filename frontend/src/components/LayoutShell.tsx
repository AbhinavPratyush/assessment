import React from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { LanguageToggle } from './LanguageToggle';
import { useAuth } from '../context/AuthContext';

export function LayoutShell({ children }: { children: React.ReactNode }) {
  const { t } = useTranslation();
  const { student, signOut } = useAuth();

  return (
    <div className="min-h-screen bg-slate-50 text-slate-800">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-4xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <Link to="/" className="flex flex-col">
            <span className="text-lg font-bold text-brand">{t('app.title')}</span>
            <span className="text-xs text-slate-500">{t('app.subtitle')}</span>
          </Link>
          <div className="flex items-center gap-3">
            <LanguageToggle />
            {student && (
              <button
                type="button"
                onClick={signOut}
                className="min-h-[44px] rounded-lg border border-slate-200 px-3 text-sm font-medium text-slate-700 hover:bg-slate-100"
              >
                {t('app.signOut')}
              </button>
            )}
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-4xl px-4 py-6 sm:py-8">{children}</main>
    </div>
  );
}

