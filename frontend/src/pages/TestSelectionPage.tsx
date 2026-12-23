import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Navigate, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Clock, ListChecks, Lock, Trash2 } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';
import { StepProgress } from '../components/StepProgress';
import { PrivacyDeletionModal } from '../components/PrivacyDeletionModal';
import { useAuth } from '../context/AuthContext';
import { apiFetch } from '../lib/api';

interface TestSummary {
  code: string;
  moduleType: 'QUESTIONNAIRE' | 'TMT';
  nameEn: string;
  nameHi: string;
  descriptionEn: string;
  descriptionHi: string;
  estimatedMinutes: number;
  questionCount: number;
  status: 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED';
  activeAttemptId: number | null;
  latestCompletedAttemptId?: number | null;
  dailyLimitReached: boolean;
  lockReason: string | null;
}

export function TestSelectionPage() {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const { student, loading, signOut } = useAuth();
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [launchingCode, setLaunchingCode] = useState<string | null>(null);
  const [launchError, setLaunchError] = useState<string | null>(null);

  const { data: tests = [], isLoading } = useQuery({
    queryKey: ['available-tests'],
    queryFn: () => apiFetch<TestSummary[]>('/tests', {}, true),
    enabled: Boolean(student),
  });

  if (loading) {
    return (
      <LayoutShell>
        <div className="rounded-2xl bg-white p-8 text-center text-slate-600">Loading...</div>
      </LayoutShell>
    );
  }

  if (!student) {
    return <Navigate to="/verify-otp" replace />;
  }

  const isHi = i18n.language === 'hi';
  const anyDailyLocked = tests.some((item) => item.dailyLimitReached);

  const handleLaunch = async (test: TestSummary) => {
    setLaunchError(null);
    setLaunchingCode(test.code);
    try {
      const attempt = await apiFetch<{ attemptId: number }>(
        '/attempts',
        {
          method: 'POST',
          body: JSON.stringify({ testCode: test.code, languageUsed: isHi ? 'HI' : 'EN' }),
        },
        true
      );
      if (test.moduleType === 'QUESTIONNAIRE') {
        navigate(`/questionnaire/${attempt.attemptId}`);
      } else if (test.moduleType === 'TMT') {
        navigate(`/tmt/${attempt.attemptId}`);
      }
    } catch (err) {
      setLaunchError(err instanceof Error ? err.message : t('errors.generic'));
    } finally {
      setLaunchingCode(null);
    }
  };

  return (
    <LayoutShell>
      <StepProgress currentStep={3} />

      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
          <div>
            <h1 className="text-xl font-bold text-slate-900 sm:text-2xl">
              {t('tests.welcome', { name: student.fullName })}
            </h1>
            <p className="mt-1 text-sm text-slate-600">
              {t('tests.meta', {
                classLevel: student.classLevel,
                section: student.section,
                rollNo: student.rollNo,
                school: student.schoolName,
              })}
            </p>
          </div>
          <button
            type="button"
            onClick={() => setDeleteOpen(true)}
            className="inline-flex min-h-[44px] items-center gap-2 self-start rounded-lg border border-red-200 px-3.5 text-sm font-medium text-red-600 hover:bg-red-50"
          >
            <Trash2 className="h-4 w-4" />
            <span>{t('tests.privacyButton')}</span>
          </button>
        </div>

        {anyDailyLocked && (
          <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
            {t('tests.dailyLimitBanner')}
          </div>
        )}

        <div className="mt-4 rounded-xl bg-brand-soft/60 p-3.5 text-sm text-slate-700">
          {t('tests.phaseNotice')}
        </div>

        {launchError && (
          <div role="alert" className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700">
            {launchError}
          </div>
        )}

        <h2 className="mt-6 text-lg font-semibold text-slate-900">{t('tests.title')}</h2>

        {isLoading ? (
          <div className="mt-4 space-y-3">
            <div className="h-28 animate-pulse rounded-xl bg-slate-100" />
            <div className="h-28 animate-pulse rounded-xl bg-slate-100" />
          </div>
        ) : tests.length === 0 ? (
          <div className="mt-4 rounded-xl border border-dashed border-slate-300 p-8 text-center">
            <p className="font-semibold text-slate-800">{t('tests.emptyTitle')}</p>
            <p className="mt-1 text-sm text-slate-600">{t('tests.emptyBody')}</p>
          </div>
        ) : (
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            {tests.map((test) => {
              const title = t(`tests.customNames.${test.code}`, {
                defaultValue: isHi ? test.nameHi : test.nameEn,
              });
              const desc = isHi ? test.descriptionHi : test.descriptionEn;
              const badgeColor =
                test.status === 'COMPLETED'
                  ? 'bg-teal-100 text-teal-800'
                  : test.status === 'IN_PROGRESS'
                  ? 'bg-indigo-100 text-indigo-800'
                  : 'bg-slate-100 text-slate-700';

              return (
                <article
                  key={test.code}
                  className="flex flex-col justify-between rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
                >
                  <div>
                    <div className="flex items-start justify-between gap-2">
                      <h3 className="text-base font-bold text-slate-900">{title}</h3>
                      <span className={`shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold ${badgeColor}`}>
                        {t(`tests.status.${test.status}`)}
                      </span>
                    </div>
                    <p className="mt-2 text-sm text-slate-600">{desc}</p>
                    <div className="mt-4 flex flex-wrap gap-4 text-xs font-medium text-slate-500">
                      <span className="inline-flex items-center gap-1">
                        <Clock className="h-4 w-4" />
                        {t('tests.duration', { minutes: test.estimatedMinutes })}
                      </span>
                      <span className="inline-flex items-center gap-1">
                        <ListChecks className="h-4 w-4" />
                        {t('tests.items', { count: test.questionCount })}
                      </span>
                    </div>
                  </div>

                  <div className="mt-5">
                    {test.dailyLimitReached || test.lockReason === 'RETAKE_COOLDOWN' ? (
                      <div className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-lg bg-slate-100 px-4 text-sm font-medium text-slate-500">
                        <Lock className="h-4 w-4" />
                        <span>
                          {test.lockReason === 'RETAKE_COOLDOWN'
                            ? t('tmt.retakeCooldown')
                            : t('tests.lockedDaily')}
                        </span>
                      </div>
                    ) : test.status === 'COMPLETED' ? (
                      test.latestCompletedAttemptId ? (
                        <button
                          type="button"
                          onClick={() => navigate(`/reports/attempt/${test.latestCompletedAttemptId}`)}
                          className="min-h-[44px] w-full rounded-lg border border-accent bg-teal-50 px-4 text-sm font-semibold text-accent hover:bg-teal-100"
                        >
                          {t('report.viewReport')}
                        </button>
                      ) : (
                        <button
                          type="button"
                          disabled
                          className="min-h-[44px] w-full rounded-lg bg-teal-50 px-4 text-sm font-semibold text-accent"
                        >
                          {t('tests.completedLabel')}
                        </button>
                      )
                    ) : (
                      <button
                        type="button"
                        disabled={launchingCode === test.code}
                        onClick={() => handleLaunch(test)}
                        className="min-h-[44px] w-full rounded-lg bg-brand px-4 text-sm font-semibold text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                      >
                        {test.status === 'IN_PROGRESS' ? t('tests.resume') : t('tests.start')}
                      </button>
                    )}
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </div>

      <PrivacyDeletionModal
        open={deleteOpen}
        onClose={() => setDeleteOpen(false)}
        onDeleted={() => {
          setDeleteOpen(false);
          signOut();
          navigate('/', { replace: true });
        }}
      />
    </LayoutShell>
  );
}

