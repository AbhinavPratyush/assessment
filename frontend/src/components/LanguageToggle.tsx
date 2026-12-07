import { useTranslation } from 'react-i18next';
import { persistLanguage } from '../i18n';

export function LanguageToggle() {
  const { i18n } = useTranslation();
  const current = i18n.language === 'hi' ? 'hi' : 'en';

  const switchTo = (lang: 'en' | 'hi') => {
    i18n.changeLanguage(lang);
    persistLanguage(lang);
  };

  return (
    <div
      role="group"
      aria-label="Language switch"
      className="inline-flex rounded-lg border border-slate-200 bg-white p-1 shadow-sm"
    >
      <button
        type="button"
        onClick={() => switchTo('en')}
        className={`min-h-[44px] rounded-md px-3 text-sm font-semibold transition ${
          current === 'en' ? 'bg-brand text-white' : 'text-slate-700 hover:bg-slate-100'
        }`}
      >
        EN
      </button>
      <button
        type="button"
        onClick={() => switchTo('hi')}
        className={`min-h-[44px] rounded-md px-3 text-sm font-semibold transition ${
          current === 'hi' ? 'bg-brand text-white' : 'text-slate-700 hover:bg-slate-100'
        }`}
      >
        हिंदी
      </button>
    </div>
  );
}

