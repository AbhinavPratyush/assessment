import { useQuery } from '@tanstack/react-query';
import { Navigate, useNavigate, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Download, FileCheck2, Mail } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';
import { useAuth } from '../context/AuthContext';
import { apiFetch } from '../lib/api';

interface ReportStatus {
  reportId: number | null;
  attemptId: number;
  language: string;
  emailStatus: 'PENDING' | 'SENT' | 'FAILED';
  retries: number;
  pdfReady: boolean;
  downloadUrl: string | null;
  tokenExpiresAt: string | null;
}

export function ReportStatusPage() {
  const { attemptId } = useParams<{ attemptId: string }>();
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { student, loading: authLoading } = useAuth();

  const { data: status } = useQuery({
    queryKey: ['report-status', attemptId],
    queryFn: () => apiFetch<ReportStatus>(`/reports/by-attempt/${attemptId}`, {}, true),
    enabled: Boolean(student && attemptId),
    refetchInterval: (query) => {
      const data = query.state.data;
      if (!data || !data.pdfReady || data.emailStatus === 'PENDING') {
        return 3000;
      }
      return false;
    },
  });

  if (authLoading) {
    return (
      <LayoutShell>
        <div className="rounded-2xl bg-white p-8 text-center text-slate-600">Loading...</div>
      </LayoutShell>
    );
  }

  if (!student) {
    return <Navigate to="/verify-otp" replace />;
  }

  const emailStatus = status?.emailStatus || 'PENDING';
  const badgeStyle =
    emailStatus === 'SENT'
      ? 'bg-teal-100 text-teal-800'
      : emailStatus === 'FAILED'
      ? 'bg-amber-100 text-amber-800'
      : 'bg-indigo-100 text-indigo-800';

  return (
    <LayoutShell>
      <div className="mx-auto max-w-xl rounded-2xl border border-slate-200 bg-white p-6 text-center shadow-sm sm:p-8">
        <FileCheck2 className="mx-auto h-12 w-12 text-brand" />
        <h1 className="mt-4 text-2xl font-bold text-slate-900">{t('report.onWayTitle')}</h1>
        <p className="mt-2 text-base text-slate-600">{t('report.onWayBody')}</p>

        <div className="mt-6 rounded-xl border border-slate-200 bg-slate-50 p-4">
          <div className="flex items-center justify-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <Mail className="h-4 w-4" />
            <span>{t('report.emailStatusLabel')}</span>
          </div>
          <div className="mt-2">
            <span className={`inline-block rounded-full px-3 py-1 text-sm font-semibold ${badgeStyle}`}>
              {t(`report.status.${emailStatus}`)}
            </span>
          </div>
        </div>

        <div className="mt-6">
          {status?.pdfReady && status.downloadUrl ? (
            <>
              <a
                href={status.downloadUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl bg-accent px-6 py-3 text-base font-semibold text-white shadow-sm hover:bg-teal-700"
              >
                <Download className="h-5 w-5" />
                <span>{t('report.downloadCta')}</span>
              </a>
              <p className="mt-2 text-xs text-slate-500">{t('report.linkExpiryNote')}</p>
            </>
          ) : (
            <div className="inline-flex min-h-[44px] items-center justify-center rounded-xl bg-brand-soft px-5 py-3 text-sm font-medium text-brand">
              {t('report.preparingPdf')}
            </div>
          )}
        </div>

        <div className="mt-6 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
          {t('report.disclaimerNote')}
        </div>

        <button
          type="button"
          onClick={() => navigate('/tests')}
          className="mt-6 min-h-[44px] rounded-xl border border-slate-300 px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50"
        >
          {t('questionnaire.backToTests')}
        </button>
      </div>
    </LayoutShell>
  );
}

