import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Navigate, useNavigate, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { CheckCircle2, Monitor } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';
import { useAuth } from '../context/AuthContext';
import { apiFetch, ApiError } from '../lib/api';
import {
  createInitialTrialState,
  detectDeviceTelemetry,
  isViewportEligible,
  processTmtTap,
  TmtLayout,
  TmtNode,
  TmtPartType,
  TmtTrialState,
} from '../lib/tmt';

type Stage =
  | 'INSTRUCTIONS_A'
  | 'PRACTICE_A'
  | 'PRACTICE_A_DONE'
  | 'TEST_A'
  | 'INSTRUCTIONS_B'
  | 'PRACTICE_B'
  | 'PRACTICE_B_DONE'
  | 'TEST_B'
  | 'COMPLETE';

const MAX_TRIAL_MS = 300_000;

export function TmtRunnerPage() {
  const { attemptId } = useParams<{ attemptId: string }>();
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const { student, loading: authLoading } = useAuth();

  const [viewportWidth, setViewportWidth] = useState<number>(() =>
    typeof window !== 'undefined' ? window.innerWidth : 1024
  );
  const [stage, setStage] = useState<Stage>('INSTRUCTIONS_A');
  const [practiceARuns, setPracticeARuns] = useState(0);
  const [practiceBRuns, setPracticeBRuns] = useState(0);
  const [trialState, setTrialState] = useState<TmtTrialState>(createInitialTrialState);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [wrongFlashSeq, setWrongFlashSeq] = useState<number | null>(null);

  const trialStartRef = useRef<number>(0);
  const lastPointerTypeRef = useRef<string>('mouse');

  useEffect(() => {
    const onResize = () => setViewportWidth(window.innerWidth);
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  const { data: layouts = [], isLoading } = useQuery({
    queryKey: ['tmt-layouts'],
    queryFn: () => apiFetch<TmtLayout[]>('/tmt/layouts', {}, true),
    enabled: Boolean(student),
  });

  const layoutMap = useMemo(() => {
    const m: Partial<Record<TmtPartType, TmtLayout>> = {};
    for (const l of layouts) m[l.partType] = l;
    return m;
  }, [layouts]);

  const activePartType: TmtPartType | null =
    stage === 'PRACTICE_A'
      ? 'PRACTICE_A'
      : stage === 'TEST_A'
      ? 'TEST_A'
      : stage === 'PRACTICE_B'
      ? 'PRACTICE_B'
      : stage === 'TEST_B'
      ? 'TEST_B'
      : null;

  const activeLayout = activePartType ? layoutMap[activePartType] : undefined;
  const isHi = i18n.language === 'hi';

  const startTrial = (nextStage: Stage) => {
    setError(null);
    setTrialState(createInitialTrialState());
    setElapsedSec(0);
    setWrongFlashSeq(null);
    trialStartRef.current = performance.now();
    setStage(nextStage);
  };

  const submitTrialToServer = async (
    partType: TmtPartType,
    trialNumber: number,
    finalState: TmtTrialState,
    timedOut: boolean
  ) => {
    if (!attemptId) return;
    setSubmitting(true);
    setError(null);
    const telemetry = detectDeviceTelemetry(lastPointerTypeRef.current);
    try {
      await apiFetch(
        '/tmt/trials',
        {
          method: 'POST',
          body: JSON.stringify({
            attemptId: Number(attemptId),
            partType,
            trialNumber,
            timedOut,
            ...telemetry,
            taps: finalState.taps,
          }),
        },
        true
      );

      if (partType === 'PRACTICE_A') {
        setPracticeARuns((c) => c + 1);
        setStage('PRACTICE_A_DONE');
      } else if (partType === 'TEST_A') {
        setStage('INSTRUCTIONS_B');
      } else if (partType === 'PRACTICE_B') {
        setPracticeBRuns((c) => c + 1);
        setStage('PRACTICE_B_DONE');
      } else if (partType === 'TEST_B') {
        await apiFetch(`/tmt/attempts/${attemptId}/complete`, { method: 'POST' }, true);
        navigate(`/reports/attempt/${attemptId}`, { replace: true });
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    } finally {
      setSubmitting(false);
    }
  };

  useEffect(() => {
    if (!activePartType || !activeLayout || submitting || trialState.completed) return;
    const interval = window.setInterval(() => {
      const elapsedMs = performance.now() - trialStartRef.current;
      setElapsedSec(Math.min(300, Math.floor(elapsedMs / 1000)));
      if (elapsedMs >= MAX_TRIAL_MS) {
        window.clearInterval(interval);
        const trialNum =
          activePartType === 'PRACTICE_A'
            ? practiceARuns + 1
            : activePartType === 'PRACTICE_B'
            ? practiceBRuns + 1
            : 1;
        submitTrialToServer(activePartType, trialNum, trialState, true);
      }
    }, 250);
    return () => window.clearInterval(interval);
  }, [activePartType, activeLayout, submitting, trialState, practiceARuns, practiceBRuns]);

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

  if (!isViewportEligible(viewportWidth)) {
    return (
      <LayoutShell>
        <div className="mx-auto max-w-lg rounded-2xl border border-amber-200 bg-white p-8 text-center shadow-sm">
          <Monitor className="mx-auto h-12 w-12 text-amber-600" />
          <h1 className="mt-4 text-xl font-bold text-slate-900">{t('tmt.screenTooSmallTitle')}</h1>
          <p className="mt-2 text-sm text-slate-600">{t('tmt.screenTooSmallBody')}</p>
          <button
            type="button"
            onClick={() => navigate('/tests')}
            className="mt-6 min-h-[44px] rounded-xl bg-brand px-6 py-2.5 text-sm font-semibold text-white"
          >
            {t('questionnaire.backToTests')}
          </button>
        </div>
      </LayoutShell>
    );
  }

  const handleNodePointerDown = (e: React.PointerEvent<SVGGElement>, node: TmtNode) => {
    e.preventDefault();
    if (!activeLayout || !activePartType || submitting || trialState.completed) return;
    lastPointerTypeRef.current = e.pointerType || 'mouse';
    const tMs = Math.max(0, performance.now() - trialStartRef.current);
    const nextState = processTmtTap(
      trialState,
      activeLayout.nodes,
      node,
      tMs,
      isHi ? 'hi' : 'en',
      node.x,
      node.y
    );
    setTrialState(nextState);
    if (nextState.lastWrongSeq !== null) {
      setWrongFlashSeq(nextState.lastWrongSeq);
      window.setTimeout(() => setWrongFlashSeq(null), 350);
    }
    if (nextState.completed) {
      const trialNum =
        activePartType === 'PRACTICE_A'
          ? practiceARuns + 1
          : activePartType === 'PRACTICE_B'
          ? practiceBRuns + 1
          : 1;
      submitTrialToServer(activePartType, trialNum, nextState, false);
    }
  };

  if (stage === 'COMPLETE') {
    return (
      <LayoutShell>
        <div className="mx-auto max-w-xl rounded-2xl border border-teal-200 bg-white p-8 text-center shadow-sm">
          <CheckCircle2 className="mx-auto h-12 w-12 text-accent" />
          <h1 className="mt-4 text-2xl font-bold text-slate-900">{t('tmt.doneTitle')}</h1>
          <p className="mt-2 text-base text-slate-600">{t('tmt.doneBody')}</p>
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

  if (stage === 'INSTRUCTIONS_A' || stage === 'INSTRUCTIONS_B') {
    const isA = stage === 'INSTRUCTIONS_A';
    return (
      <LayoutShell>
        <div className="mx-auto max-w-2xl rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
          <h1 className="text-2xl font-bold text-slate-900">
            {isA ? t('tmt.partATitle') : t('tmt.partBTitle')}
          </h1>
          <p className="mt-3 text-base text-slate-600">{isA ? t('tmt.partABody') : t('tmt.partBBody')}</p>
          <button
            type="button"
            onClick={() => startTrial(isA ? 'PRACTICE_A' : 'PRACTICE_B')}
            className="mt-6 min-h-[44px] rounded-xl bg-brand px-6 py-3 text-base font-semibold text-white hover:bg-indigo-700"
          >
            {t('tmt.startPractice')}
          </button>
        </div>
      </LayoutShell>
    );
  }

  if (stage === 'PRACTICE_A_DONE' || stage === 'PRACTICE_B_DONE') {
    const isA = stage === 'PRACTICE_A_DONE';
    const runsUsed = isA ? practiceARuns : practiceBRuns;
    const repeatsRemaining = Math.max(0, 3 - runsUsed);
    return (
      <LayoutShell>
        <div className="mx-auto max-w-xl rounded-2xl border border-indigo-200 bg-white p-8 text-center shadow-sm">
          <h1 className="text-2xl font-bold text-slate-900">{t('tmt.practiceDoneTitle')}</h1>
          <p className="mt-2 text-base text-slate-600">
            {t('tmt.practiceDoneBody', { errors: trialState.errorCount })}
          </p>
          <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:justify-center">
            <button
              type="button"
              onClick={() => startTrial(isA ? 'TEST_A' : 'TEST_B')}
              className="min-h-[44px] rounded-xl bg-brand px-6 py-3 text-base font-semibold text-white hover:bg-indigo-700"
            >
              {t('tmt.startTest')}
            </button>
            {repeatsRemaining > 0 && (
              <button
                type="button"
                onClick={() => startTrial(isA ? 'PRACTICE_A' : 'PRACTICE_B')}
                className="min-h-[44px] rounded-xl border border-slate-300 px-5 py-3 text-sm font-semibold text-slate-700 hover:bg-slate-50"
              >
                {t('tmt.repeatPractice', { remaining: repeatsRemaining })}
              </button>
            )}
          </div>
        </div>
      </LayoutShell>
    );
  }

  const isPractice = activePartType === 'PRACTICE_A' || activePartType === 'PRACTICE_B';
  const expectedNode = activeLayout?.nodes[trialState.expectedIndex];
  const expectedLabel = expectedNode ? (isHi ? expectedNode.labelHi : expectedNode.labelEn) : '';

  return (
    <LayoutShell>
      <div className="mx-auto max-w-4xl rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-6">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2 text-sm font-semibold">
          <span className="rounded-lg bg-brand-soft px-3 py-1 text-brand">
            {isPractice ? t('tmt.practiceLabel') : t('tmt.testLabel')} — {activePartType?.replace('_', ' ')}
          </span>
          {isPractice && expectedLabel && (
            <span className="text-accent">{t('tmt.nextTarget', { target: expectedLabel })}</span>
          )}
          <div className="flex items-center gap-4 text-slate-700">
            <span className={trialState.errorCount > 0 ? 'text-red-600' : ''}>
              {t('tmt.wrongTaps', { count: trialState.errorCount })}
            </span>
            <span>{t('tmt.timeElapsed', { seconds: elapsedSec })}</span>
          </div>
        </div>

        {wrongFlashSeq !== null && (
          <div className="mb-2 rounded-lg bg-red-50 px-3 py-1.5 text-center text-xs font-semibold text-red-700">
            {t('tmt.wrongTapFlash')}
          </div>
        )}
        {error && (
          <div role="alert" className="mb-3 rounded-lg bg-red-50 p-3 text-sm text-red-700">
            {error}
          </div>
        )}

        {activeLayout && (
          <svg
            viewBox={`0 0 ${activeLayout.canvasWidth} ${activeLayout.canvasHeight}`}
            className="w-full select-none rounded-xl border border-slate-200 bg-slate-50"
            style={{ touchAction: 'none' }}
          >
            {/* Completed connecting lines */}
            {activeLayout.nodes.map((node, idx) => {
              if (idx === 0 || idx >= trialState.expectedIndex) return null;
              const prev = activeLayout.nodes[idx - 1];
              return (
                <line
                  key={`line-${node.seq}`}
                  x1={prev.x}
                  y1={prev.y}
                  x2={node.x}
                  y2={node.y}
                  stroke="#0d9488"
                  strokeWidth={3}
                  strokeLinecap="round"
                />
              );
            })}

            {activeLayout.nodes.map((node, idx) => {
              const visited = idx < trialState.expectedIndex;
              const isFlashing = wrongFlashSeq === node.seq;
              const label = isHi ? node.labelHi : node.labelEn;
              return (
                <g
                  key={node.seq}
                  onPointerDown={(e) => handleNodePointerDown(e, node)}
                  style={{ cursor: visited ? 'default' : 'pointer' }}
                >
                  <circle
                    cx={node.x}
                    cy={node.y}
                    r={26}
                    fill={isFlashing ? '#fee2e2' : visited ? '#eef2ff' : '#ffffff'}
                    stroke={isFlashing ? '#dc2626' : visited ? '#0d9488' : '#4f46e5'}
                    strokeWidth={isFlashing ? 4 : 2.5}
                  />
                  <text
                    x={node.x}
                    y={node.y + 6}
                    textAnchor="middle"
                    fontSize={18}
                    fontWeight={700}
                    fill={isFlashing ? '#b91c1c' : '#1f2937'}
                  >
                    {label}
                  </text>
                </g>
              );
            })}
          </svg>
        )}
      </div>
    </LayoutShell>
  );
}
