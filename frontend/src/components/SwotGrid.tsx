export interface SwotQuadrantData {
  title: string;
  subtitle: string;
  bullets: string[];
}

export interface SwotSnapshotData {
  heading: string;
  intro: string;
  draftNotice: string;
  strengths: SwotQuadrantData;
  weaknesses: SwotQuadrantData;
  opportunities: SwotQuadrantData;
  threats: SwotQuadrantData;
}

const QUADRANT_STYLES = [
  { key: 'strengths' as const, card: 'border-emerald-200 bg-emerald-50', title: 'text-emerald-700' },
  { key: 'weaknesses' as const, card: 'border-orange-200 bg-orange-50', title: 'text-orange-700' },
  { key: 'opportunities' as const, card: 'border-indigo-200 bg-indigo-50', title: 'text-indigo-700' },
  { key: 'threats' as const, card: 'border-red-200 bg-red-50', title: 'text-red-700' },
];

export function SwotGrid({ swot }: { swot: SwotSnapshotData }) {
  return (
    <section aria-label={swot.heading} className="mt-6">
      <div className="flex flex-wrap items-baseline justify-between gap-2 border-b-2 border-indigo-50 pb-1">
        <h2 className="text-lg font-bold text-brand">{swot.heading}</h2>
        <span className="rounded bg-amber-50 px-2 py-0.5 text-[11px] font-medium text-amber-800 border border-amber-200">
          {swot.draftNotice}
        </span>
      </div>
      <p className="mt-1.5 text-sm text-slate-500">{swot.intro}</p>

      <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2">
        {QUADRANT_STYLES.map(({ key, card, title }) => {
          const q = swot[key];
          return (
            <div key={key} className={`rounded-xl border p-4 ${card}`}>
              <h3 className={`text-base font-bold ${title}`}>{q.title}</h3>
              <p className="mt-0.5 text-xs text-slate-500">{q.subtitle}</p>
              <ul className="mt-2 list-disc space-y-1 pl-4 text-sm text-slate-800">
                {q.bullets.map((bullet, idx) => (
                  <li key={idx}>{bullet}</li>
                ))}
              </ul>
            </div>
          );
        })}
      </div>
    </section>
  );
}

