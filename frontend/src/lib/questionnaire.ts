export interface OptionDisplay {
  optionId: number;
  textEn: string;
  textHi: string;
}

export interface AttemptQuestionItem {
  questionId: number;
  blockNumber: number;
  displayIndex: number;
  shownOrder: 'AB' | 'BA';
  options: OptionDisplay[];
}

export interface SavedAnswer {
  chosenOptionId: number;
  shownOrder: string;
  responseTimeMs: number;
}

export function findResumeIndex(
  items: Pick<AttemptQuestionItem, 'questionId'>[],
  savedAnswers: Record<number, SavedAnswer>
): number {
  if (items.length === 0) return 0;
  const idx = items.findIndex((item) => !savedAnswers[item.questionId]);
  return idx === -1 ? items.length - 1 : idx;
}

export function isBlockTransition(
  prevItem: Pick<AttemptQuestionItem, 'blockNumber'> | undefined,
  nextItem: Pick<AttemptQuestionItem, 'blockNumber'> | undefined
): boolean {
  if (!prevItem || !nextItem) return false;
  return nextItem.blockNumber > prevItem.blockNumber;
}

export function computeProgressStats(
  items: Pick<AttemptQuestionItem, 'questionId' | 'blockNumber'>[],
  savedAnswers: Record<number, SavedAnswer>,
  currentIndex: number
) {
  const total = items.length;
  const answered = items.filter((item) => Boolean(savedAnswers[item.questionId])).length;
  const currentItem = items[currentIndex];
  const blockNumber = currentItem ? currentItem.blockNumber : 1;
  const percent = total === 0 ? 0 : Math.round((answered / total) * 100);
  return { total, answered, blockNumber, percent };
}

