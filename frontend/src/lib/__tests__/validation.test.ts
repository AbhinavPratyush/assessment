import { describe, expect, it } from 'vitest';
import { registrationSchema } from '../validation';

const baseValid = {
  fullName: 'Aarav Kumar',
  classLevel: 9,
  section: 'B',
  schoolName: 'Sunrise Public School',
  schoolCity: 'Patna',
  rollNo: '23',
  dob: '2011-05-10',
  gender: 'MALE',
  board: 'CBSE' as const,
  preferredLanguage: 'BOTH' as const,
  studentEmail: 'aarav@example.com',
  parentName: 'Sunita Devi',
  parentPhone: '+919876543210',
  parentEmail: 'parent@example.com',
  consentAccepted: true,
};

describe('registrationSchema', () => {
  it('accepts a valid Class 9 student without stream', () => {
    const res = registrationSchema.safeParse(baseValid);
    expect(res.success).toBe(true);
  });

  it('requires stream for Classes 11 and 12', () => {
    const missing = registrationSchema.safeParse({ ...baseValid, classLevel: 11, stream: '' });
    expect(missing.success).toBe(false);
    if (!missing.success) {
      expect(missing.error.issues.some((i) => i.path.includes('stream'))).toBe(true);
    }

    const valid = registrationSchema.safeParse({ ...baseValid, classLevel: 12, stream: 'SCIENCE_PCM' });
    expect(valid.success).toBe(true);
  });

  it('requires typed schoolName of at least 2 characters and allows optional city', () => {
    const missing = registrationSchema.safeParse({
      ...baseValid,
      schoolName: '',
      schoolCity: '',
    });
    expect(missing.success).toBe(false);

    const valid = registrationSchema.safeParse({
      ...baseValid,
      schoolName: 'Sunrise High School',
      schoolCity: '',
    });
    expect(valid.success).toBe(true);
  });

  it('requires parentEmail and DPDP consent checkbox', () => {
    const noConsent = registrationSchema.safeParse({ ...baseValid, consentAccepted: false });
    expect(noConsent.success).toBe(false);

    const noParentEmail = registrationSchema.safeParse({ ...baseValid, parentEmail: '' });
    expect(noParentEmail.success).toBe(false);
  });

  it('rejects today or future date of birth', () => {
    const today = new Date().toISOString().slice(0, 10);
    const futureRes = registrationSchema.safeParse({ ...baseValid, dob: today });
    expect(futureRes.success).toBe(false);
  });
});

