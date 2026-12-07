import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { LayoutShell } from '../components/LayoutShell';
import { StepProgress } from '../components/StepProgress';
import { apiFetch, ApiError } from '../lib/api';
import { RegistrationFormValues, registrationSchema } from '../lib/validation';

interface SchoolItem {
  id: number;
  name: string;
  code: string;
  city: string;
  board: string;
}

export function RegisterPage() {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);

  const { data: schools = [] } = useQuery({
    queryKey: ['schools'],
    queryFn: () => apiFetch<SchoolItem[]>('/schools'),
  });

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<RegistrationFormValues>({
    resolver: zodResolver(registrationSchema),
    defaultValues: {
      classLevel: 9,
      board: 'CBSE',
      preferredLanguage: 'BOTH',
      gender: 'PREFER_NOT_TO_SAY',
      consentAccepted: false,
    },
  });

  const classLevel = Number(watch('classLevel'));
  const schoolSelection = watch('schoolSelection');

  const onSubmit = async (values: RegistrationFormValues) => {
    setServerError(null);
    const payload = {
      fullName: values.fullName,
      classLevel: values.classLevel,
      stream: values.classLevel >= 11 ? values.stream : null,
      section: values.section,
      schoolId: values.schoolSelection === 'OTHER' ? null : Number(values.schoolSelection),
      otherSchoolName: values.schoolSelection === 'OTHER' ? values.otherSchoolName : null,
      otherSchoolCity: values.schoolSelection === 'OTHER' ? values.otherSchoolCity : null,
      rollNo: values.rollNo,
      dob: values.dob,
      gender: values.gender,
      studentEmail: values.studentEmail,
      parentName: values.parentName,
      parentPhone: values.parentPhone,
      parentEmail: values.parentEmail,
      board: values.board,
      preferredLanguage: values.preferredLanguage,
      consentAccepted: values.consentAccepted,
      consentLanguage: i18n.language === 'hi' ? 'hi' : 'en',
    };

    try {
      await apiFetch('/students', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      navigate('/verify-otp', { state: { email: values.studentEmail, justRegistered: true } });
    } catch (err) {
      setServerError(err instanceof ApiError ? err.message : t('errors.generic'));
    }
  };

  const errMsg = (msg?: string) => (msg ? t(msg) : null);

  return (
    <LayoutShell>
      <StepProgress currentStep={1} />
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <h1 className="text-xl font-bold text-slate-900 sm:text-2xl">{t('register.title')}</h1>
        <p className="mt-1 text-sm text-slate-600">{t('register.subtitle')}</p>

        {serverError && (
          <div role="alert" className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3.5 text-sm text-red-700">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-6 space-y-5">
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-slate-700">
                {t('register.fullName')} *
                <input
                  type="text"
                  {...register('fullName')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.fullName && <p className="mt-1 text-xs text-red-600">{errMsg(errors.fullName.message)}</p>}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.classLevel')} *
                <select
                  {...register('classLevel')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                >
                  {[8, 9, 10, 11, 12].map((c) => (
                    <option key={c} value={c}>
                      {c}
                    </option>
                  ))}
                </select>
              </label>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.section')} *
                <input
                  type="text"
                  placeholder="A"
                  {...register('section')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.section && <p className="mt-1 text-xs text-red-600">{errMsg(errors.section.message)}</p>}
            </div>

            {classLevel >= 11 && (
              <div className="sm:col-span-2">
                <label className="block text-sm font-medium text-slate-700">
                  {t('register.stream')} *
                  <select
                    {...register('stream')}
                    className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                  >
                    <option value="">{t('register.selectStream')}</option>
                    <option value="SCIENCE_PCM">{t('register.streams.SCIENCE_PCM')}</option>
                    <option value="SCIENCE_PCB">{t('register.streams.SCIENCE_PCB')}</option>
                    <option value="COMMERCE">{t('register.streams.COMMERCE')}</option>
                    <option value="HUMANITIES">{t('register.streams.HUMANITIES')}</option>
                    <option value="VOCATIONAL">{t('register.streams.VOCATIONAL')}</option>
                  </select>
                </label>
                {errors.stream && <p className="mt-1 text-xs text-red-600">{errMsg(errors.stream.message)}</p>}
              </div>
            )}

            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-slate-700">
                {t('register.school')} *
                <select
                  {...register('schoolSelection')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                >
                  <option value="">{t('register.selectSchool')}</option>
                  {schools.map((s) => (
                    <option key={s.id} value={String(s.id)}>
                      {s.name} ({s.city})
                    </option>
                  ))}
                  <option value="OTHER">{t('register.otherSchoolOption')}</option>
                </select>
              </label>
              {errors.schoolSelection && (
                <p className="mt-1 text-xs text-red-600">{errMsg(errors.schoolSelection.message)}</p>
              )}
            </div>

            {schoolSelection === 'OTHER' && (
              <>
                <div>
                  <label className="block text-sm font-medium text-slate-700">
                    {t('register.otherSchoolName')} *
                    <input
                      type="text"
                      {...register('otherSchoolName')}
                      className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                    />
                  </label>
                  {errors.otherSchoolName && (
                    <p className="mt-1 text-xs text-red-600">{errMsg(errors.otherSchoolName.message)}</p>
                  )}
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-700">
                    {t('register.otherSchoolCity')} *
                    <input
                      type="text"
                      {...register('otherSchoolCity')}
                      className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                    />
                  </label>
                  {errors.otherSchoolCity && (
                    <p className="mt-1 text-xs text-red-600">{errMsg(errors.otherSchoolCity.message)}</p>
                  )}
                </div>
              </>
            )}

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.rollNo')} *
                <input
                  type="text"
                  {...register('rollNo')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.rollNo && <p className="mt-1 text-xs text-red-600">{errMsg(errors.rollNo.message)}</p>}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.dob')} *
                <input
                  type="date"
                  {...register('dob')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.dob && <p className="mt-1 text-xs text-red-600">{errMsg(errors.dob.message)}</p>}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.gender')}
                <select
                  {...register('gender')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                >
                  <option value="PREFER_NOT_TO_SAY">{t('register.genderOptions.PREFER_NOT_TO_SAY')}</option>
                  <option value="FEMALE">{t('register.genderOptions.FEMALE')}</option>
                  <option value="MALE">{t('register.genderOptions.MALE')}</option>
                  <option value="OTHER">{t('register.genderOptions.OTHER')}</option>
                </select>
              </label>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.board')} *
                <select
                  {...register('board')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                >
                  <option value="CBSE">CBSE</option>
                  <option value="BSEB">BSEB</option>
                  <option value="ICSE">ICSE</option>
                  <option value="OTHER">Other</option>
                </select>
              </label>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.preferredLanguage')} *
                <select
                  {...register('preferredLanguage')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 bg-white px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                >
                  <option value="EN">{t('register.langOptions.EN')}</option>
                  <option value="HI">{t('register.langOptions.HI')}</option>
                  <option value="BOTH">{t('register.langOptions.BOTH')}</option>
                </select>
              </label>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.studentEmail')} *
                <input
                  type="email"
                  {...register('studentEmail')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.studentEmail && (
                <p className="mt-1 text-xs text-red-600">{errMsg(errors.studentEmail.message)}</p>
              )}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.parentName')} *
                <input
                  type="text"
                  {...register('parentName')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.parentName && (
                <p className="mt-1 text-xs text-red-600">{errMsg(errors.parentName.message)}</p>
              )}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                {t('register.parentPhone')} *
                <input
                  type="tel"
                  {...register('parentPhone')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.parentPhone && (
                <p className="mt-1 text-xs text-red-600">{errMsg(errors.parentPhone.message)}</p>
              )}
            </div>

            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-slate-700">
                {t('register.parentEmail')} *
                <input
                  type="email"
                  {...register('parentEmail')}
                  className="mt-1.5 w-full min-h-[44px] rounded-lg border border-slate-300 px-3 text-base focus:border-brand focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </label>
              {errors.parentEmail && (
                <p className="mt-1 text-xs text-red-600">{errMsg(errors.parentEmail.message)}</p>
              )}
            </div>
          </div>

          <div className="rounded-xl border border-indigo-200 bg-brand-soft/60 p-4">
            <h2 className="text-sm font-bold text-slate-900">{t('register.consentBoxTitle')}</h2>
            <p className="mt-1.5 text-sm text-slate-700">{t('register.consentBody')}</p>
            <label className="mt-3 flex min-h-[44px] cursor-pointer items-start gap-3">
              <input
                type="checkbox"
                {...register('consentAccepted')}
                className="mt-1 h-5 w-5 rounded border-slate-300 text-brand focus:ring-brand"
              />
              <span className="text-sm font-medium text-slate-900">{t('register.consentCheckbox')} *</span>
            </label>
            {errors.consentAccepted && (
              <p className="mt-1 text-xs text-red-600">{errMsg(errors.consentAccepted.message)}</p>
            )}
          </div>

          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <button
              type="submit"
              disabled={isSubmitting}
              className="min-h-[44px] rounded-xl bg-brand px-6 py-3 text-base font-semibold text-white shadow-sm hover:bg-indigo-700 disabled:opacity-50"
            >
              {isSubmitting ? t('register.submitting') : t('register.submit')}
            </button>
            <Link to="/verify-otp" className="text-sm font-medium text-brand hover:underline">
              {t('register.alreadyRegistered')}
            </Link>
          </div>
        </form>
      </div>
    </LayoutShell>
  );
}

