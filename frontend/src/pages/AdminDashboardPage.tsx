import { useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Navigate, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Download, LogOut, RefreshCw, Upload } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';
import { apiUrl } from '../lib/api';
import { ADMIN_TOKEN_KEY, ADMIN_USER_KEY, AdminUserInfo } from './AdminLoginPage';

interface CohortRow {
  attemptId: number;
  studentId: number;
  rollNo: string;
  studentName: string;
  schoolId: number;
  schoolName: string;
  classLevel: number;
  stream: string | null;
  testCode: string;
  status: string;
  resultCode: string | null;
  reportId: number | null;
  emailStatus: string | null;
  retries: number;
}

interface AdminQuestion {
  id: number;
  externalItemId: number;
  dimension: string;
  blockNumber: number;
  active: boolean;
  poleA: string;
  textEnA: string;
  textHiA: string;
  poleB: string;
  textEnB: string;
  textHiB: string;
}

interface AgeCoverage {
  ageYears: number;
  minSampleN: number;
  readyForUse: boolean;
}

interface SchoolItem {
  id: number;
  name: string;
}

async function adminFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem(ADMIN_TOKEN_KEY);
  const headers = new Headers(init.headers || {});
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (init.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  const res = await fetch(apiUrl(path), { ...init, headers });
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return (await res.json()) as T;
}

async function downloadAdminFile(path: string, filename: string) {
  const token = localStorage.getItem(ADMIN_TOKEN_KEY);
  const res = await fetch(apiUrl(path), {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!res.ok) throw new Error(`Download failed (${res.status})`);
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

export function AdminDashboardPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const token = localStorage.getItem(ADMIN_TOKEN_KEY);
  const userJson = localStorage.getItem(ADMIN_USER_KEY);
  const adminUser: AdminUserInfo | null = userJson ? JSON.parse(userJson) : null;

  const [tab, setTab] = useState<'cohorts' | 'questions' | 'norms'>('cohorts');
  const [schoolFilter, setSchoolFilter] = useState<string>('');
  const [classFilter, setClassFilter] = useState<string>('');
  const [testFilter, setTestFilter] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [csvText, setCsvText] = useState<string>(
    'age_years,metric,mean,sd,n,scale,source,version\n'
  );
  const [feedback, setFeedback] = useState<string | null>(null);

  if (!token || !adminUser) {
    return <Navigate to="/admin/login" replace />;
  }

  const isGlobalAdmin = adminUser.role === 'ROLE_ADMIN';

  const { data: schools = [] } = useQuery({
    queryKey: ['schools'],
    queryFn: async () => {
      const res = await fetch(apiUrl('/schools'));
      return (await res.json()) as SchoolItem[];
    },
  });

  const queryParams = new URLSearchParams();
  if (isGlobalAdmin && schoolFilter) queryParams.set('schoolId', schoolFilter);
  if (classFilter) queryParams.set('classLevel', classFilter);
  if (testFilter) queryParams.set('testCode', testFilter);
  if (statusFilter) queryParams.set('status', statusFilter);

  const { data: cohorts = [], refetch: refetchCohorts } = useQuery({
    queryKey: ['admin-cohorts', queryParams.toString()],
    queryFn: () => adminFetch<CohortRow[]>(`/admin/cohorts/attempts?${queryParams.toString()}`),
  });

  const { data: questions = [], refetch: refetchQuestions } = useQuery({
    queryKey: ['admin-questions'],
    queryFn: () => adminFetch<AdminQuestion[]>('/admin/questions'),
    enabled: isGlobalAdmin && tab === 'questions',
  });

  const { data: coverage = [], refetch: refetchCoverage } = useQuery({
    queryKey: ['admin-norms-coverage'],
    queryFn: () => adminFetch<AgeCoverage[]>('/admin/tmt/norms/coverage'),
    enabled: isGlobalAdmin && tab === 'norms',
  });

  const handleLogout = () => {
    localStorage.removeItem(ADMIN_TOKEN_KEY);
    localStorage.removeItem(ADMIN_USER_KEY);
    navigate('/admin/login');
  };

  const handleResend = async (reportId: number) => {
    await adminFetch(`/admin/reports/${reportId}/resend`, { method: 'POST' });
    setFeedback(`Email resend queued for report #${reportId}`);
    refetchCohorts();
  };

  const handleReimportSeed = async () => {
    const res = await adminFetch<{ importedCount: number }>('/admin/questions/reimport', { method: 'POST' });
    setFeedback(`Re-imported ${res.importedCount} questions from seed file.`);
    refetchQuestions();
  };

  const handleToggleActive = async (q: AdminQuestion) => {
    await adminFetch(`/admin/questions/${q.id}`, {
      method: 'PUT',
      body: JSON.stringify({
        externalItemId: q.externalItemId,
        dimension: q.dimension,
        blockNumber: q.blockNumber,
        active: !q.active,
        poleA: q.poleA,
        textEnA: q.textEnA,
        textHiA: q.textHiA,
        poleB: q.poleB,
        textEnB: q.textEnB,
        textHiB: q.textHiB,
      }),
    });
    queryClient.invalidateQueries({ queryKey: ['admin-questions'] });
  };

  const handleImportNorms = async () => {
    const res = await adminFetch<{ importedCount: number }>('/admin/tmt/norms/import', {
      method: 'POST',
      headers: { 'Content-Type': 'text/plain' },
      body: csvText,
    });
    setFeedback(`Imported ${res.importedCount} TMT norm rows.`);
    refetchCoverage();
  };

  return (
    <LayoutShell>
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
          <div>
            <h1 className="text-xl font-bold text-slate-900">{t('admin.dashboardTitle')}</h1>
            <p className="text-xs text-slate-500">
              {adminUser.fullName} ({adminUser.role})
              {adminUser.schoolName ? ` — ${adminUser.schoolName}` : ''}
            </p>
          </div>
          <button
            type="button"
            onClick={handleLogout}
            className="inline-flex min-h-[44px] items-center gap-2 rounded-lg border border-slate-200 px-3 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <LogOut className="h-4 w-4" />
            <span>{t('app.signOut')}</span>
          </button>
        </div>

        <div className="mt-4 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => setTab('cohorts')}
            className={`min-h-[44px] rounded-lg px-4 text-sm font-semibold ${
              tab === 'cohorts' ? 'bg-brand text-white' : 'bg-slate-100 text-slate-700'
            }`}
          >
            {t('admin.tabCohorts')}
          </button>
          {isGlobalAdmin && (
            <>
              <button
                type="button"
                onClick={() => setTab('questions')}
                className={`min-h-[44px] rounded-lg px-4 text-sm font-semibold ${
                  tab === 'questions' ? 'bg-brand text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                {t('admin.tabQuestions')}
              </button>
              <button
                type="button"
                onClick={() => setTab('norms')}
                className={`min-h-[44px] rounded-lg px-4 text-sm font-semibold ${
                  tab === 'norms' ? 'bg-brand text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                {t('admin.tabNorms')}
              </button>
            </>
          )}
        </div>

        {feedback && (
          <div className="mt-4 rounded-xl bg-teal-50 p-3 text-sm text-teal-800">{feedback}</div>
        )}

        {tab === 'cohorts' && (
          <div className="mt-5">
            <div className="grid gap-3 sm:grid-cols-4">
              {isGlobalAdmin && (
                <select
                  value={schoolFilter}
                  onChange={(e) => setSchoolFilter(e.target.value)}
                  className="min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-sm"
                >
                  <option value="">All Schools</option>
                  {schools.map((s) => (
                    <option key={s.id} value={String(s.id)}>
                      {s.name}
                    </option>
                  ))}
                </select>
              )}
              <select
                value={classFilter}
                onChange={(e) => setClassFilter(e.target.value)}
                className="min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-sm"
              >
                <option value="">All Classes</option>
                {[8, 9, 10, 11, 12].map((c) => (
                  <option key={c} value={String(c)}>
                    Class {c}
                  </option>
                ))}
              </select>
              <select
                value={testFilter}
                onChange={(e) => setTestFilter(e.target.value)}
                className="min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-sm"
              >
                <option value="">All Tests</option>
                <option value="PTI-DRAFT-2">SWOT analysis test</option>
                <option value="TMT-V1">Psychometric assessment</option>
              </select>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                className="min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-sm"
              >
                <option value="">All Statuses</option>
                <option value="IN_PROGRESS">IN_PROGRESS</option>
                <option value="SUBMITTED">SUBMITTED</option>
              </select>
            </div>

            <div className="mt-4 flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => downloadAdminFile('/admin/exports/cohorts.csv', 'cohort-summary-minimal-pii.csv')}
                className="inline-flex min-h-[44px] items-center gap-1.5 rounded-lg border border-slate-300 px-3 text-sm font-semibold text-slate-700 hover:bg-slate-50"
              >
                <Download className="h-4 w-4" />
                <span>{t('admin.exportCohort')}</span>
              </button>
              <button
                type="button"
                onClick={() => downloadAdminFile('/admin/exports/pilot-items.csv', 'pilot-item-analysis.csv')}
                className="inline-flex min-h-[44px] items-center gap-1.5 rounded-lg border border-indigo-200 bg-brand-soft px-3 text-sm font-semibold text-brand hover:bg-indigo-100"
              >
                <Download className="h-4 w-4" />
                <span>{t('admin.exportPilot')}</span>
              </button>
            </div>

            <div className="mt-4 overflow-x-auto">
              <table className="w-full border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                    <th className="p-2.5">Student</th>
                    <th className="p-2.5">Class</th>
                    <th className="p-2.5">Test</th>
                    <th className="p-2.5">Status</th>
                    <th className="p-2.5">Email</th>
                    <th className="p-2.5">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {cohorts.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="p-6 text-center text-slate-500">
                        {t('admin.noRecords')}
                      </td>
                    </tr>
                  ) : (
                    cohorts.map((row) => (
                      <tr key={row.attemptId} className="border-b border-slate-100">
                        <td className="p-2.5">
                          <div className="font-medium text-slate-900">{row.studentName}</div>
                          <div className="text-xs text-slate-500">
                            Roll {row.rollNo} • {row.schoolName}
                          </div>
                        </td>
                        <td className="p-2.5">{row.classLevel}</td>
                        <td className="p-2.5">{row.testCode}</td>
                        <td className="p-2.5">
                          <span className="rounded bg-slate-100 px-2 py-0.5 text-xs font-semibold">
                            {row.status} {row.resultCode ? `(${row.resultCode})` : ''}
                          </span>
                        </td>
                        <td className="p-2.5 text-xs">{row.emailStatus || '-'}</td>
                        <td className="p-2.5">
                          {row.reportId && (
                            <div className="flex flex-wrap gap-1.5">
                              <button
                                type="button"
                                onClick={() =>
                                  downloadAdminFile(`/admin/reports/${row.reportId}/download`, `report-${row.reportId}.pdf`)
                                }
                                className="rounded border border-slate-300 px-2 py-1 text-xs font-semibold hover:bg-slate-50"
                              >
                                {t('admin.downloadPdf')}
                              </button>
                              <button
                                type="button"
                                onClick={() => handleResend(row.reportId!)}
                                className="rounded border border-indigo-200 px-2 py-1 text-xs font-semibold text-brand hover:bg-brand-soft"
                              >
                                {t('admin.resendEmail')}
                              </button>
                            </div>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {isGlobalAdmin && tab === 'questions' && (
          <div className="mt-5">
            <div className="mb-4 flex justify-between items-center">
              <span className="text-sm text-slate-600">{questions.length} items loaded</span>
              <button
                type="button"
                onClick={handleReimportSeed}
                className="inline-flex min-h-[44px] items-center gap-2 rounded-lg bg-brand px-4 text-sm font-semibold text-white"
              >
                <RefreshCw className="h-4 w-4" />
                <span>{t('admin.reimportSeed')}</span>
              </button>
            </div>
            <div className="max-h-[480px] space-y-2 overflow-y-auto">
              {questions.map((q) => (
                <div key={q.id} className="rounded-xl border border-slate-200 p-3 text-sm">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-slate-900">
                      #{q.externalItemId} • {q.dimension} (Block {q.blockNumber})
                    </span>
                    <button
                      type="button"
                      onClick={() => handleToggleActive(q)}
                      className={`rounded px-2.5 py-1 text-xs font-semibold ${
                        q.active ? 'bg-teal-100 text-teal-800' : 'bg-slate-200 text-slate-600'
                      }`}
                    >
                      {q.active ? 'Active' : 'Inactive'}
                    </button>
                  </div>
                  <p className="mt-1 text-xs text-slate-600">
                    <b>{q.poleA}:</b> {q.textEnA} | {q.textHiA}
                  </p>
                  <p className="text-xs text-slate-600">
                    <b>{q.poleB}:</b> {q.textEnB} | {q.textHiB}
                  </p>
                </div>
              ))}
            </div>
          </div>
        )}

        {isGlobalAdmin && tab === 'norms' && (
          <div className="mt-5 space-y-5">
            <div className="grid gap-3 sm:grid-cols-5">
              {coverage.map((c) => (
                <div
                  key={c.ageYears}
                  className={`rounded-xl border p-3 text-center ${
                    c.readyForUse ? 'border-teal-200 bg-teal-50' : 'border-amber-200 bg-amber-50'
                  }`}
                >
                  <div className="text-xs font-semibold text-slate-500">Age {c.ageYears}</div>
                  <div className="mt-1 text-lg font-bold text-slate-900">n = {c.minSampleN}</div>
                  <div className="text-xs font-medium">{c.readyForUse ? 'Active (n >= 30)' : 'Pending (< 30)'}</div>
                </div>
              ))}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                Paste TMT Norms CSV (`age_years,metric,mean,sd,n,scale,source,version`):
                <textarea
                  rows={5}
                  value={csvText}
                  onChange={(e) => setCsvText(e.target.value)}
                  className="mt-1.5 w-full rounded-xl border border-slate-300 p-3 font-mono text-xs"
                />
              </label>
              <button
                type="button"
                onClick={handleImportNorms}
                className="mt-2 inline-flex min-h-[44px] items-center gap-2 rounded-lg bg-brand px-4 text-sm font-semibold text-white"
              >
                <Upload className="h-4 w-4" />
                <span>{t('admin.importNormsCsv')}</span>
              </button>
            </div>
          </div>
        )}
      </div>
    </LayoutShell>
  );
}

