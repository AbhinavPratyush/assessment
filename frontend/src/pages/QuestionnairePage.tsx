import { useEffect, useRef, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Navigate, useNavigate, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { CheckCircle2, Flag, PauseCircle } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';
import { useAuth } from '../context/AuthContext';
import { apiFetch, ApiError } from '../lib/api';
import {
  AttemptQuestionItem,
  computeProgressStats,
  findResumeIndex,
  isBlockTransition,
  SavedAnswer,
} from '../lib/questionnaire';

interface AttemptState {
  attemptId: number;
  testCode: string;
  status: string;
  languageUsed: string;
  totalQuestions: number;
  items: AttemptQuestionItem[];
  savedAnswers: Record<number, SavedAnswer>;
  flaggedQuestionIds: number[];
}

interface PublicConfig {
  pilotMode: boolean;
}

export function QuestionnairePage() {
  const { attemptId } = useParams<{ attemptId: string }>();
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const { student, loading: authLoading } = useAuth();

  const [currentIndex, setCurrentIndex] = useState<number>(0);
  const [initialized, setInitialized] = useState(false);
  const [answersMap, setAnswersMap] = useState<Record<number, SavedAnswer>>({});
  const [flaggedSet, setFlaggedSet] = useState<Set<number>>(new Set());
  const [breakBlock, setBreakBlock] = useState<number | null>(null);
  const [submitted, setSubmitted] = useState(false);
  const [saving, setSaving] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const questionDisplayedAt = useRef<number>(performance.now());

  const { data: config } = useQuery({
    queryKey: ['public-config'],
    queryFn: () => apiFetch<PublicConfig>('/config/public', {}, true),
    enabled: Boolean(student),
  });

  const { data: attempt, isLoading } = useQuery({
    queryKey: ['attempt', attemptId],
    queryFn: () => apiFetch<AttemptState>(`/attempts/${attemptId}`, {}, true),
    enabled: Boolean(student && attemptId),
  });

  useEffect(() => {
    if (attempt && !initialized) {
      setAnswersMap(attempt.savedAnswers || {});
      setFlaggedSet(new Set(attempt.flaggedQuestionIds || []));
      setCurrentIndex(findResumeIndex(attempt.items, attempt.savedAnswers || {}));
      if (attempt.status === 'SUBMITTED') {
        setSubmitted(true);
      }
      setInitialized(true);
      questionDisplayedAt.current = performance.now();
    }
  }, [attempt, initialized]);

  useEffect(() => {
    questionDisplayedAt.current = performance.now();
  }, [currentIndex, breakBlock]);

  if (authLoading || isLoading) {
    return (
      <LayoutShell>
        <div className="rounded-2xl bg-white p-8 text-center text-slate-600">Loading...</div>
      </LayoutShell>
    );
  }

  if (!student) {
    return <Navigate to="/verify-otp" replace />;
  }

  if (!attempt) {
    return (
      <LayoutShell>
        <div className="rounded-2xl bg-white p-8 text-center text-red-600">{t('errors.generic')}</div>
      </LayoutShell>
    );
  }

  if (submitted) {
    return (
      <LayoutShell>
        <div className="mx-auto max-w-xl rounded-2xl border border-teal-200 bg-white p-8 text-center shadow-sm">
          <CheckCircle2 className="mx-auto h-12 w-12 text-accent" />
          <h1 className="mt-4 text-2xl font-bold text-slate-900">{t('questionnaire.doneTitle')}</h1>
          <p className="mt-2 text-base text-slate-600">{t('questionnaire.doneBody')}</p>
          <button
            type="button"
            onClick={() => navigate('/tests')}
            className="mt-6 min-h-[44px] rounded-xl bg-brand px-6 py-3 text-base font-semibold text-white hover:bg-indigo-700"
          >
            {t('questionnaire.backToTests')}
          </button>
        </div>
      </LayoutShell>
    );
  }

  const items = attempt.items;
  const currentItem = items[currentIndex];
  const stats = computeProgressStats(items, answersMap, currentIndex);
  const isHi = i18n.language === 'hi';
  const allAnswered = stats.answered === stats.total && stats.total > 0;

  const handleSelectOption = async (optionId: number) => {
    if (!currentItem || saving) return;
    setError(null);
    setSaving(true);
    const elapsedMs = Math.max(0, Math.round(performance.now() - questionDisplayedAt.current));
    const langCode = isHi ? 'HI' : 'EN';
    try {
      const saved = await apiFetch<SavedAnswer>(
        `/attempts/${attempt.attemptId}/answers`,
        {
          method: 'PUT',
          body: JSON.stringify({
            questionId: currentItem.questionId,
            chosenOptionId: optionId,
            shownOrder: currentItem.shownOrder,
            responseTimeMs: elapsedMs,
            languageUsed: langCode,
          }),
        },
        true
      );
      setAnswersMap((prev) => ({ ...prev, [currentItem.questionId]: saved }));

      if (currentIndex + 1 < items.length) {
        const nextItem = items[currentIndex + 1];
        if (isBlockTransition(currentItem, nextItem)) {
          setBreakBlock(currentItem.blockNumber);
        }
        setCurrentIndex(currentIndex + 1);
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    } finally {
      setSaving(false);
    }
  };

  const handleFlag = async () => {
    if (!currentItem) return;
    try {
      await apiFetch(
        `/attempts/${attempt.attemptId}/flags`,
        {
          method: 'POST',
          body: JSON.stringify({
            questionId: currentItem.questionId,
            languageUsed: isHi ? 'HI' : 'EN',
          }),
        },
        true
      );
      setFlaggedSet((prev) => new Set(prev).add(currentItem.questionId));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    }
  };

  const handleSubmit = async () => {
    setError(null);
    setSubmitting(true);
    try {
      await apiFetch(`/attempts/${attempt.attemptId}/submit`, { method: 'POST' }, true);
      navigate(`/reports/attempt/${attempt.attemptId}`, { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    } finally {
      setSubmitting(false);
    }
  };

  if (breakBlock !== null) {
    return (
      <LayoutShell>
        <div className="mx-auto max-w-xl rounded-2xl border border-indigo-200 bg-white p-8 text-center shadow-sm">
          <PauseCircle className="mx-auto h-12 w-12 text-brand" />
          <h1 className="mt-4 text-2xl font-bold text-slate-900">
            {t('questionnaire.breakTitle', { block: breakBlock })}
          </h1>
          <p className="mt-2 text-base text-slate-600">{t('questionnaire.breakBody')}</p>
          <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:justify-center">
            <button
              type="button"
              onClick={() => setBreakBlock(null)}
              className="min-h-[44px] rounded-xl bg-brand px-6 py-3 text-base font-semibold text-white hover:bg-indigo-700"
            >
              {t('questionnaire.breakContinue', { nextBlock: breakBlock + 1 })}
            </button>
            <button
              type="button"
              onClick={() => navigate('/tests')}
              className="min-h-[44px] rounded-xl border border-slate-300 px-5 py-3 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              {t('questionnaire.saveAndExit')}
            </button>
          </div>
        </div>
      </LayoutShell>
    );
  }

  const savedChoice = currentItem ? answersMap[currentItem.questionId]?.chosenOptionId : undefined;
  const isFlagged = currentItem ? flaggedSet.has(currentItem.questionId) : false;

  return (
    <LayoutShell>
      <div className="mx-auto max-w-2xl">
        <div className="mb-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-2 text-sm font-semibold text-slate-700">
            <span className="rounded-lg bg-brand-soft px-3 py-1 text-brand">
              {t('questionnaire.blockProgress', { block: stats.blockNumber })}
            </span>
            <span>{t('questionnaire.questionProgress', { current: currentIndex + 1, total: stats.total })}</span>
            <span className="text-xs text-slate-500">
              {saving ? t('questionnaire.saving') : t('questionnaire.answeredProgress', { answered: stats.answered, total: stats.total })}
            </span>
          </div>
          <div className="mt-3 h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
            <div
              className="h-full rounded-full bg-brand transition-all duration-300"
              style={{ width: `${stats.percent}%` }}
            />
          </div>
          <p className="mt-2.5 text-xs text-slate-500">{t('questionnaire.instructions')}</p>
        </div>

        {error && (
          <div role="alert" className="mb-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700">
            {error}
          </div>
        )}

        {currentItem && (
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-8">
            <p className="text-base font-semibold text-slate-900 sm:text-lg">{t('questionnaire.optionPrompt')}</p>

            <div className="mt-5 space-y-3.5">
              {currentItem.options.map((opt, idx) => {
                const selected = savedChoice === opt.optionId;
                return (
                  <button
                    key={opt.optionId}
                    type="button"
                    disabled={saving}
                    onClick={() => handleSelectOption(opt.optionId)}
                    className={`flex min-h-[72px] w-full items-center gap-4 rounded-xl border-2 p-4 text-left transition ${selected
                        ? 'border-brand bg-brand-soft/70 text-slate-900 shadow-sm'
                        : 'border-slate-200 bg-white text-slate-800 hover:border-indigo-300 hover:bg-slate-50'
                      }`}
                  >
                    <span
                      className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-sm font-bold ${selected ? 'bg-brand text-white' : 'bg-slate-100 text-slate-700'
                        }`}
                    >
                      {idx + 1}
                    </span>
                    <span className="text-base leading-relaxed">{isHi ? opt.textHi : opt.textEn}</span>
                  </button>
                );
              })}
            </div>

            {config?.pilotMode && (
              <div className="mt-5 flex justify-end">
                <button
                  type="button"
                  onClick={handleFlag}
                  disabled={isFlagged}
                  className={`inline-flex min-h-[44px] items-center gap-1.5 rounded-lg px-3 text-xs font-medium ${isFlagged ? 'bg-amber-50 text-amber-800' : 'text-slate-500 hover:bg-slate-100'
                    }`}
                >
                  <Flag className="h-3.5 w-3.5" />
                  <span>{isFlagged ? t('questionnaire.confusingSaved') : t('questionnaire.confusingBtn')}</span>
                </button>
              </div>
            )}

            <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-5">
              <button
                type="button"
                disabled={currentIndex === 0}
                onClick={() => setCurrentIndex((i) => Math.max(0, i - 1))}
                className="min-h-[44px] rounded-xl border border-slate-300 px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-40"
              >
                {t('questionnaire.previous')}
              </button>

              <button
                type="button"
                onClick={() => navigate('/tests')}
                className="min-h-[44px] rounded-xl px-4 text-sm font-medium text-slate-600 hover:bg-slate-100"
              >
                {t('questionnaire.saveAndExit')}
              </button>

              {currentIndex + 1 < items.length && (
                <button
                  type="button"
                  disabled={!savedChoice}
                  onClick={() => setCurrentIndex((i) => Math.min(items.length - 1, i + 1))}
                  className="min-h-[44px] rounded-xl bg-slate-800 px-5 text-sm font-semibold text-white hover:bg-slate-900 disabled:opacity-40"
                >
                  {t('questionnaire.next')}
                </button>
              )}
            </div>
          </div>
        )}

        {allAnswered && (
          <div className="mt-5 rounded-2xl border border-teal-200 bg-teal-50/70 p-6 text-center">
            <h2 className="text-lg font-bold text-slate-900">{t('questionnaire.submitReadyTitle')}</h2>
            <p className="mt-1 text-sm text-slate-700">{t('questionnaire.submitReadyBody')}</p>
            <button
              type="button"
              disabled={submitting}
              onClick={handleSubmit}
              className="mt-4 min-h-[44px] rounded-xl bg-accent px-8 py-3 text-base font-semibold text-white shadow-sm hover:bg-teal-700 disabled:opacity-50"
            >
              {submitting ? t('questionnaire.submitting') : t('questionnaire.submitCta')}
            </button>
          </div>
        )}
      </div>
    </LayoutShell>
  );
}
