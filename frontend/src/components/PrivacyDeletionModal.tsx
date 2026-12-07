import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { apiFetch, ApiError } from '../lib/api';

interface PrivacyDeletionModalProps {
  open: boolean;
  onClose: () => void;
  onDeleted: () => void;
}

export function PrivacyDeletionModal({ open, onClose, onDeleted }: PrivacyDeletionModalProps) {
  const { t } = useTranslation();
  const [confirmText, setConfirmText] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (!open) return null;

  const handleDelete = async () => {
    setError(null);
    setSubmitting(true);
    try {
      await apiFetch('/students/me', { method: 'DELETE' }, true);
      onDeleted();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : t('errors.generic'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="dpdp-delete-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
    >
      <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
        <h2 id="dpdp-delete-title" className="text-lg font-bold text-red-600">
          {t('privacy.title')}
        </h2>
        <p className="mt-2 text-sm text-slate-600">{t('privacy.body')}</p>

        <label className="mt-4 block text-sm font-medium text-slate-700">
          {t('privacy.confirmPrompt')}
          <input
            type="text"
            value={confirmText}
            onChange={(e) => setConfirmText(e.target.value)}
            placeholder="DELETE"
            className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-sm focus:border-red-600 focus:outline-none focus:ring-2 focus:ring-red-200"
          />
        </label>

        {error && (
          <p className="mt-3 rounded-lg bg-red-50 p-2.5 text-sm text-red-700">{error}</p>
        )}

        <div className="mt-5 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <button
            type="button"
            onClick={onClose}
            disabled={submitting}
            className="min-h-[44px] rounded-lg border border-slate-300 px-4 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            {t('privacy.cancel')}
          </button>
          <button
            type="button"
            disabled={confirmText.trim().toUpperCase() !== 'DELETE' || submitting}
            onClick={handleDelete}
            className="min-h-[44px] rounded-lg bg-red-600 px-4 text-sm font-semibold text-white hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {submitting ? t('privacy.deleting') : t('privacy.confirmButton')}
          </button>
        </div>
      </div>
    </div>
  );
}

