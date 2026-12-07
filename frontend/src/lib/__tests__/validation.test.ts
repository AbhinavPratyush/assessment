import { describe, expect, it } from 'vitest';
import { registrationSchema } from '../validation';

const baseValid = {
  fullName: 'Aarav Kumar',
  classLevel: 9,
  section: 'B',
  schoolSelection: '1',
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

  it('requires otherSchoolName and otherSchoolCity when OTHER is selected', () => {
    const missing = registrationSchema.safeParse({
      ...baseValid,
      schoolSelection: 'OTHER',
      otherSchoolName: '',
      otherSchoolCity: '',
    });
    expect(missing.success).toBe(false);

    const valid = registrationSchema.safeParse({
      ...baseValid,
      schoolSelection: 'OTHER',
      otherSchoolName: 'Sunrise High School',
      otherSchoolCity: 'Patna',
    });
    expect(valid.success).toBe(true);
  });

  it('requires parentEmail and DPDP consent checkbox', () => {
    const noConsent = registrationSchema.safeParse({ ...baseValid, consentAccepted: false });
    expect(noConsent.success).toBe(false);

    const noParentEmail = registrationSchema.safeParse({ ...baseValid, parentEmail: '' });
    expect(noParentEmail.success).toBe(false);
  });
});

