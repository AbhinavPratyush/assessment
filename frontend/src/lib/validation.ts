import { z } from 'zod';

export const registrationSchema = z
  .object({
    fullName: z.string().trim().min(2, 'errors.required').max(200),
    classLevel: z.coerce.number().int().min(8).max(12),
    stream: z.string().optional(),
    section: z.string().trim().min(1, 'errors.required').max(32),
    schoolName: z.string().trim().min(2, 'errors.required').max(255),
    schoolCity: z.string().trim().max(120).optional(),
    rollNo: z.string().trim().min(1, 'errors.required').max(64),
    dob: z
      .string()
      .min(1, 'errors.required')
      .refine((v) => {
        if (!/^\d{4}-\d{2}-\d{2}$/.test(v)) return false;
        const today = new Date().toISOString().slice(0, 10);
        return v < today;
      }, 'errors.invalidDob'),
    gender: z.string().optional(),
    board: z.enum(['CBSE', 'BSEB', 'ICSE', 'OTHER']),
    preferredLanguage: z.enum(['EN', 'HI', 'BOTH']),
    studentEmail: z.string().trim().email('errors.invalidEmail'),
    parentName: z.string().trim().min(2, 'errors.required').max(200),
    parentPhone: z
      .string()
      .trim()
      .regex(/^[0-9+\-\s]{8,20}$/, 'errors.invalidPhone'),
    parentEmail: z.string().trim().email('errors.invalidEmail'),
    consentAccepted: z.boolean().refine((v) => v === true, { message: 'errors.consentRequired' }),
  })
  .superRefine((data, ctx) => {
    if (data.classLevel >= 11 && (!data.stream || data.stream.trim() === '')) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        message: 'errors.streamRequired',
        path: ['stream'],
      });
    }
  });

export type RegistrationFormValues = z.infer<typeof registrationSchema>;

