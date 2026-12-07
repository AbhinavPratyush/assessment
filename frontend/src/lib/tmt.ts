export type TmtPartType = 'PRACTICE_A' | 'TEST_A' | 'PRACTICE_B' | 'TEST_B';

export interface TmtNode {
  seq: number;
  labelEn: string;
  labelHi: string;
  x: number;
  y: number;
}

export interface TmtLayout {
  partType: TmtPartType;
  version: string;
  canvasWidth: number;
  canvasHeight: number;
  nodes: TmtNode[];
}

export interface TmtTapEvent {
  target: string;
  tapped: string;
  correct: boolean;
  tMs: number;
  x: number;
  y: number;
}

export interface TmtTrialState {
  expectedIndex: number;
  errorCount: number;
  taps: TmtTapEvent[];
  completed: boolean;
  lastWrongSeq: number | null;
}

export function isViewportEligible(width: number): boolean {
  return width >= 768;
}

export function createInitialTrialState(): TmtTrialState {
  return {
    expectedIndex: 0,
    errorCount: 0,
    taps: [],
    completed: false,
    lastWrongSeq: null,
  };
}

export function processTmtTap(
  state: TmtTrialState,
  nodes: TmtNode[],
  tappedNode: TmtNode,
  tMs: number,
  language: 'en' | 'hi',
  clickX: number,
  clickY: number
): TmtTrialState {
  if (state.completed || state.expectedIndex >= nodes.length) {
    return state;
  }

  const expectedNode = nodes[state.expectedIndex];
  const targetLabel = language === 'hi' ? expectedNode.labelHi : expectedNode.labelEn;
  const tappedLabel = language === 'hi' ? tappedNode.labelHi : tappedNode.labelEn;
  const isCorrect = tappedNode.seq === expectedNode.seq;

  const event: TmtTapEvent = {
    target: targetLabel,
    tapped: tappedLabel,
    correct: isCorrect,
    tMs: Math.round(tMs * 10) / 10,
    x: Math.round(clickX * 10) / 10,
    y: Math.round(clickY * 10) / 10,
  };

  if (isCorrect) {
    const nextIndex = state.expectedIndex + 1;
    return {
      expectedIndex: nextIndex,
      errorCount: state.errorCount,
      taps: [...state.taps, event],
      completed: nextIndex >= nodes.length,
      lastWrongSeq: null,
    };
  }

  return {
    expectedIndex: state.expectedIndex,
    errorCount: state.errorCount + 1,
    taps: [...state.taps, event],
    completed: false,
    lastWrongSeq: tappedNode.seq,
  };
}

export function detectDeviceTelemetry(pointerType: string) {
  const width = typeof window !== 'undefined' ? window.innerWidth : 1024;
  const height = typeof window !== 'undefined' ? window.innerHeight : 768;
  const deviceType = width >= 1024 ? 'desktop' : 'tablet';
  const browser = typeof navigator !== 'undefined' ? navigator.userAgent.slice(0, 200) : 'unknown';
  return {
    deviceType,
    pointerType: pointerType || 'mouse',
    screenWidth: width,
    screenHeight: height,
    browser,
  };
}

