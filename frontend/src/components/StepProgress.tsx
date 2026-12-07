import { useTranslation } from 'react-i18next';

export function StepProgress({ currentStep }: { currentStep: 1 | 2 | 3 }) {
  const { t } = useTranslation();
  const steps = [
    { id: 1, label: t('steps.register') },
    { id: 2, label: t('steps.verify') },
    { id: 3, label: t('steps.tests') },
  ] as const;

  return (
    <nav aria-label="Progress" className="mb-6 rounded-xl bg-brand-soft p-3">
      <ol className="grid grid-cols-3 gap-2 text-center text-xs sm:text-sm">
        {steps.map((step) => {
          const active = step.id === currentStep;
          const done = step.id < currentStep;
          return (
            <li
              key={step.id}
              className={`rounded-lg px-2 py-2 font-medium ${
                active
                  ? 'bg-brand text-white shadow-sm'
                  : done
                  ? 'bg-white text-accent font-semibold'
                  : 'text-slate-600'
              }`}
            >
              {step.label}
            </li>
          );
        })}
      </ol>
    </nav>
  );
}

