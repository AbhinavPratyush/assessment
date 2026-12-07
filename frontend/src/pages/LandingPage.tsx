import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { BookOpenCheck, Compass, ShieldCheck } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';

export function LandingPage() {
  const { t } = useTranslation();

  return (
    <LayoutShell>
      <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-10">
        <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">{t('landing.heading')}</h1>
        <p className="mt-3 text-base text-slate-600">{t('landing.lead')}</p>

        <div className="mt-6 grid gap-4 sm:grid-cols-2">
          <div className="rounded-xl border border-indigo-100 bg-brand-soft/60 p-5">
            <div className="flex items-center gap-2 text-brand font-semibold">
              <BookOpenCheck className="h-5 w-5" />
              <span>{t('landing.card1Title')}</span>
            </div>
            <p className="mt-2 text-sm text-slate-700">{t('landing.card1Body')}</p>
          </div>

          <div className="rounded-xl border border-teal-100 bg-teal-50/70 p-5">
            <div className="flex items-center gap-2 text-accent font-semibold">
              <Compass className="h-5 w-5" />
              <span>{t('landing.card2Title')}</span>
            </div>
            <p className="mt-2 text-sm text-slate-700">{t('landing.card2Body')}</p>
          </div>
        </div>

        <div className="mt-6 flex items-start gap-3 rounded-xl bg-slate-100 p-4 text-sm text-slate-700">
          <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-accent" />
          <p>{t('landing.privacyNote')}</p>
        </div>

        <div className="mt-8 flex flex-col gap-3 sm:flex-row sm:items-center">
          <Link
            to="/register"
            className="inline-flex min-h-[44px] items-center justify-center rounded-xl bg-brand px-6 py-3 text-base font-semibold text-white shadow-sm hover:bg-indigo-700 focus:outline-none focus:ring-2 focus:ring-brand focus:ring-offset-2"
          >
            {t('landing.primaryCta')}
          </Link>
          <Link
            to="/verify-otp"
            className="inline-flex min-h-[44px] items-center justify-center rounded-xl border border-slate-300 bg-white px-5 py-3 text-sm font-semibold text-slate-700 hover:bg-slate-50"
          >
            {t('landing.returningCta')}
          </Link>
        </div>
        <div className="mt-6 border-t border-slate-100 pt-4 text-right">
          <Link to="/admin/login" className="text-xs font-medium text-slate-500 hover:text-brand hover:underline">
            {t('admin.portalLink')}
          </Link>
        </div>
      </section>
    </LayoutShell>
  );
}

