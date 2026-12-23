import { describe, it, expect } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { createElement } from 'react';
import { SwotGrid, SwotSnapshotData } from '../../components/SwotGrid';
import en from '../../i18n/locales/en.json';
import hi from '../../i18n/locales/hi.json';

describe('SWOT on-screen report summary component & locales', () => {
  it('renders 4 SWOT quadrants with expected subtitles and bullets', () => {
    const sampleSwot: SwotSnapshotData = {
      heading: '3. Your SWOT snapshot',
      intro: 'A quick summary of where you shine.',
      draftNotice: 'DRAFT wording for psychologist review',
      strengths: {
        title: 'Strengths',
        subtitle: 'What you do well',
        bullets: [
          'Comes up with fresh ideas and enjoys exploring "what if".',
          'Understands how others feel and helps them feel at ease.',
          'Comfortable talking things through with people.',
          'Completed both Trail Making parts with steady effort.',
        ],
      },
      weaknesses: {
        title: 'Weaknesses',
        subtitle: 'Areas to grow',
        bullets: [
          'May start many ideas and find it harder to finish them.',
          'May find it uncomfortable to give direct feedback.',
          'May leave long solo tasks late, which can add stress.',
        ],
      },
      opportunities: {
        title: 'Opportunities',
        subtitle: 'What is open to you',
        bullets: [
          'Compare humanities, commerce, science and vocational streams before selecting Class 11 subjects.',
          'Talk to 2-3 adults working in fields you enjoy before Class 10 ends.',
          'Try small creative projects like a blog, model or school showcase.',
        ],
      },
      threats: {
        title: 'Threats',
        subtitle: 'Things to watch out for',
        bullets: [
          'Choosing a stream only because friends chose it.',
          'Leaving work to the last minute before exams.',
          'Phone notifications breaking your focus while studying.',
        ],
      },
    };

    const html = renderToStaticMarkup(createElement(SwotGrid, { swot: sampleSwot }));
    expect(html).toContain('3. Your SWOT snapshot');
    expect(html).toContain('Areas to grow');
    expect(html).toContain('Things to watch out for');
    expect(html).toContain('sm:grid-cols-2');
    expect(html).toContain('Completed both Trail Making parts with steady effort.');
  });

  it('includes summaryTitle and language badge labels in both en and hi locales', () => {
    expect(en.report.summaryTitle).toBeTruthy();
    expect(hi.report.summaryTitle).toBeTruthy();
    expect(en.report.englishLabel).toBeTruthy();
    expect(hi.report.hindiLabel).toBeTruthy();
  });
});

