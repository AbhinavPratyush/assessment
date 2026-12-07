import { describe, expect, it } from 'vitest';
import { computeProgressStats, findResumeIndex, isBlockTransition } from '../questionnaire';

const sampleItems = Array.from({ length: 120 }, (_, i) => ({
  questionId: i + 1,
  blockNumber: Math.floor(i / 30) + 1,
}));

describe('questionnaire block & resume helpers', () => {
  it('resumes at first unanswered item across blocks', () => {
    const saved: Record<number, { chosenOptionId: number; shownOrder: string; responseTimeMs: number }> = {};
    for (let i = 1; i <= 35; i++) {
      saved[i] = { chosenOptionId: i * 10, shownOrder: 'AB', responseTimeMs: 1500 };
    }
    expect(findResumeIndex(sampleItems, saved)).toBe(35);
    const stats = computeProgressStats(sampleItems, saved, 35);
    expect(stats.blockNumber).toBe(2);
    expect(stats.answered).toBe(35);
    expect(stats.percent).toBe(29);
  });

  it('detects block transitions at 30, 60, and 90', () => {
    expect(isBlockTransition(sampleItems[28], sampleItems[29])).toBe(false);
    expect(isBlockTransition(sampleItems[29], sampleItems[30])).toBe(true);
    expect(isBlockTransition(sampleItems[59], sampleItems[60])).toBe(true);
    expect(isBlockTransition(sampleItems[89], sampleItems[90])).toBe(true);
  });
});

