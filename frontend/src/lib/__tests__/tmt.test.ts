import { describe, expect, it } from 'vitest';
import { createInitialTrialState, isViewportEligible, processTmtTap, TmtNode } from '../tmt';

const sampleNodes: TmtNode[] = [
  { seq: 1, labelEn: '1', labelHi: '1', x: 100, y: 100 },
  { seq: 2, labelEn: 'A', labelHi: 'अ', x: 200, y: 150 },
  { seq: 3, labelEn: '2', labelHi: '2', x: 300, y: 200 },
];

describe('TMT runner engine & viewport guard', () => {
  it('blocks viewports narrower than 768px and permits 768px+', () => {
    expect(isViewportEligible(767)).toBe(false);
    expect(isViewportEligible(768)).toBe(true);
    expect(isViewportEligible(1280)).toBe(true);
  });

  it('advances on correct taps, counts wrong taps without advancing, and completes on last node', () => {
    let state = createInitialTrialState();
    state = processTmtTap(state, sampleNodes, sampleNodes[0], 500, 'en', 100, 100);
    expect(state.expectedIndex).toBe(1);
    expect(state.errorCount).toBe(0);

    // Wrong tap on node 3 while expecting A
    state = processTmtTap(state, sampleNodes, sampleNodes[2], 900, 'en', 300, 200);
    expect(state.expectedIndex).toBe(1);
    expect(state.errorCount).toBe(1);
    expect(state.lastWrongSeq).toBe(3);

    state = processTmtTap(state, sampleNodes, sampleNodes[1], 1400, 'en', 200, 150);
    expect(state.expectedIndex).toBe(2);
    expect(state.lastWrongSeq).toBeNull();

    state = processTmtTap(state, sampleNodes, sampleNodes[2], 2100, 'en', 300, 200);
    expect(state.completed).toBe(true);
    expect(state.taps).toHaveLength(4);
  });
});

