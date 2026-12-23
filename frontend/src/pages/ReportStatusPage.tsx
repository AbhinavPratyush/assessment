import { useQuery } from '@tanstack/react-query';
import { Navigate, useNavigate, useParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Download, FileCheck2, Mail } from 'lucide-react';
import { LayoutShell } from '../components/LayoutShell';
import { SwotGrid, SwotSnapshotData } from '../components/SwotGrid';
import { useAuth } from '../context/AuthContext';
import { apiFetch } from '../lib/api';

interface ScaleBarDto {
  leftLabel: string;
  rightLabel: string;
  sharePct: number;
  rightSide: boolean;
  summaryText: string;
}

interface StreamRowDto {
  direction: string;
  fit: string;
}

interface LanguageSummaryDto {
  lang: 'en' | 'hi';
  title: string;
  section1Heading: string;
  section1Intro: string;
  personalityPendingNote: string;
  typeCode: string | null;
  styleName: string | null;
  tagline: string | null;
  scaleBars: ScaleBarDto[];
  section2Heading: string;
  strengthsTitle: string;
  section2Strengths: string[];
  growthTitle: string;
  section2Growth: string[];
  studyHabitsTitle: string;
  studyHabits: string[];
  section3Swot: SwotSnapshotData;
  section4Heading: string;
  section4Note: string;
  streamChosenMode: boolean;
  directionHeader: string;
  fitHeader: string;
  streamChoiceRows: StreamRowDto[];
  actionHeader: string;
  streamChoiceActions: string[];
  streamChosenPathways: string[];
  streamChosenHabitsTitle: string;
  streamChosenHabits: string[];
  section5Heading: string;
  section5Intro: string;
  tmtPendingNote: string;
  timeA: number | null;
  timeB: number | null;
  bMinusA: number | null;
  errorsA: number | null;
  errorsB: number | null;
  tmtWhatThisTellsTitle: string;
  tmtWhatThisTellsBody: string;
}

interface ReportStatus {
  reportId: number | null;
  attemptId: number;
  language: string;
  emailStatus: 'PENDING' | 'SENT' | 'FAILED';
  retries: number;
  pdfReady: boolean;
  downloadUrl: string | null;
  tokenExpiresAt: string | null;
  summarySections?: LanguageSummaryDto[];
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
      <div className="mx-auto max-w-3xl space-y-6">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 text-center shadow-sm sm:p-8">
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

        {status?.summarySections && status.summarySections.length > 0 && (
          <div className="space-y-6">
            <h2 className="text-lg font-bold text-slate-800">{t('report.summaryTitle')}</h2>
            {status.summarySections.map((sec) => (
              <article
                key={sec.lang}
                lang={sec.lang}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8"
              >
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 pb-3">
                  <h3 className="text-xl font-bold text-brand">{sec.title}</h3>
                  <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-brand">
                    {sec.lang === 'hi' ? t('report.hindiLabel') : t('report.englishLabel')}
                  </span>
                </div>

                {/* Section 1 */}
                <section className="mt-5">
                  <h4 className="border-b-2 border-indigo-50 pb-1 text-lg font-bold text-brand">
                    {sec.section1Heading}
                  </h4>
                  <p className="mt-1.5 text-sm text-slate-500">{sec.section1Intro}</p>
                  {!sec.typeCode ? (
                    <div className="mt-3 rounded-lg bg-indigo-50 p-3 text-sm text-slate-700">
                      {sec.personalityPendingNote}
                    </div>
                  ) : (
                    <>
                      <div className="mt-3 text-center">
                        <div className="text-3xl font-extrabold tracking-[0.25em] text-brand">{sec.typeCode}</div>
                        <p className="mt-1 text-sm text-slate-700">
                          <b>{sec.styleName}</b> — {sec.tagline}
                        </p>
                      </div>
                      <div className="mt-4 space-y-3">
                        {sec.scaleBars.map((bar, idx) => (
                          <div key={idx}>
                            <div className="flex justify-between text-xs font-medium text-slate-700">
                              <span>{bar.leftLabel}</span>
                              <span>{bar.rightLabel}</span>
                            </div>
                            <div className="relative mt-1 h-3 w-full overflow-hidden rounded-full bg-indigo-50">
                              <div
                                className="h-full rounded-full bg-brand"
                                style={{
                                  width: `${bar.sharePct}%`,
                                  marginLeft: bar.rightSide ? `${100 - bar.sharePct}%` : '0%',
                                }}
                              />
                            </div>
                            <p className="mt-1 text-center text-xs text-slate-500">{bar.summaryText}</p>
                          </div>
                        ))}
                      </div>
                    </>
                  )}
                </section>

                {/* Section 2 */}
                {sec.typeCode && (
                  <section className="mt-6">
                    <h4 className="border-b-2 border-indigo-50 pb-1 text-lg font-bold text-brand">
                      {sec.section2Heading}
                    </h4>
                    <h5 className="mt-3 text-sm font-bold text-slate-800">{sec.strengthsTitle}</h5>
                    <ul className="mt-1 list-disc space-y-1 pl-5 text-sm text-slate-700">
                      {sec.section2Strengths.map((item, idx) => (
                        <li key={idx}>{item}</li>
                      ))}
                    </ul>
                    <h5 className="mt-3 text-sm font-bold text-slate-800">{sec.growthTitle}</h5>
                    <ul className="mt-1 list-disc space-y-1 pl-5 text-sm text-slate-700">
                      {sec.section2Growth.map((item, idx) => (
                        <li key={idx}>{item}</li>
                      ))}
                    </ul>
                    <h5 className="mt-3 text-sm font-bold text-slate-800">{sec.studyHabitsTitle}</h5>
                    <div className="mt-1.5 rounded-lg bg-indigo-50 p-3">
                      <ul className="list-disc space-y-1 pl-5 text-sm text-slate-700">
                        {sec.studyHabits.map((item, idx) => (
                          <li key={idx}>{item}</li>
                        ))}
                      </ul>
                    </div>
                  </section>
                )}

                {/* Section 3: SWOT Snapshot */}
                <SwotGrid swot={sec.section3Swot} />

                {/* Section 4: Stream Guidance */}
                <section className="mt-6">
                  <h4 className="border-b-2 border-indigo-50 pb-1 text-lg font-bold text-brand">
                    {sec.section4Heading}
                  </h4>
                  <p className="mt-1.5 text-sm text-slate-500">{sec.section4Note}</p>
                  {sec.streamChosenMode ? (
                    <div className="mt-3 space-y-3">
                      <ul className="list-disc space-y-1 pl-5 text-sm text-slate-700">
                        {sec.streamChosenPathways.map((p, idx) => (
                          <li key={idx}>{p}</li>
                        ))}
                      </ul>
                      <h5 className="text-sm font-bold text-slate-800">{sec.streamChosenHabitsTitle}</h5>
                      <div className="rounded-lg bg-indigo-50 p-3">
                        <ul className="list-disc space-y-1 pl-5 text-sm text-slate-700">
                          {sec.streamChosenHabits.map((h, idx) => (
                            <li key={idx}>{h}</li>
                          ))}
                        </ul>
                      </div>
                    </div>
                  ) : (
                    <>
                      <div className="mt-3 overflow-x-auto">
                        <table className="w-full border-collapse text-left text-sm">
                          <thead>
                            <tr className="bg-indigo-50">
                              <th className="border border-slate-200 px-3 py-2 font-semibold">{sec.directionHeader}</th>
                              <th className="border border-slate-200 px-3 py-2 font-semibold">{sec.fitHeader}</th>
                            </tr>
                          </thead>
                          <tbody>
                            {sec.streamChoiceRows.map((r, idx) => (
                              <tr key={idx}>
                                <td className="border border-slate-200 px-3 py-2 font-medium text-slate-800">
                                  {r.direction}
                                </td>
                                <td className="border border-slate-200 px-3 py-2 text-slate-700">{r.fit}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                      <h5 className="mt-3 text-sm font-bold text-slate-800">{sec.actionHeader}</h5>
                      <ul className="mt-1 list-disc space-y-1 pl-5 text-sm text-slate-700">
                        {sec.streamChoiceActions.map((a, idx) => (
                          <li key={idx}>{a}</li>
                        ))}
                      </ul>
                    </>
                  )}
                </section>

                {/* Section 5: Trail Making Activity */}
                <section className="mt-6">
                  <h4 className="border-b-2 border-indigo-50 pb-1 text-lg font-bold text-brand">
                    {sec.section5Heading}
                  </h4>
                  <p className="mt-1.5 text-sm text-slate-500">{sec.section5Intro}</p>
                  {sec.timeA === null ? (
                    <div className="mt-3 rounded-lg bg-indigo-50 p-3 text-sm text-slate-700">
                      {sec.tmtPendingNote}
                    </div>
                  ) : (
                    <div className="mt-3 space-y-3 text-sm text-slate-700">
                      <div className="grid grid-cols-3 gap-2 rounded-xl border border-slate-200 bg-slate-50 p-3 text-center">
                        <div>
                          <div className="text-xs text-slate-500">Part A</div>
                          <div className="font-bold text-slate-900">{sec.timeA.toFixed(1)} s</div>
                          <div className="text-xs text-slate-500">Errors: {sec.errorsA ?? 0}</div>
                        </div>
                        <div>
                          <div className="text-xs text-slate-500">Part B</div>
                          <div className="font-bold text-slate-900">{sec.timeB?.toFixed(1)} s</div>
                          <div className="text-xs text-slate-500">Errors: {sec.errorsB ?? 0}</div>
                        </div>
                        <div>
                          <div className="text-xs text-slate-500">B - A</div>
                          <div className="font-bold text-slate-900">{sec.bMinusA?.toFixed(1)} s</div>
                        </div>
                      </div>
                      <p>
                        <b>{sec.tmtWhatThisTellsTitle}:</b> {sec.tmtWhatThisTellsBody}
                      </p>
                    </div>
                  )}
                </section>
              </article>
            ))}
          </div>
        )}
      </div>
    </LayoutShell>
  );
}
