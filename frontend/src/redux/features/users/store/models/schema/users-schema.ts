import { z } from "zod";
import { passwordSchema } from "@/lib/password-schema";

export const createUserSchema = z.object({
  email: z
    .string()
    .min(1, "validation.emailRequired")
    .email("validation.emailInvalid"),
  displayName: z.string().min(1, "validation.nameRequired").max(120),
  password: passwordSchema,
  role: z.string().min(1, "validation.chooseRole"),
  description: z.string().max(500, "validation.correctFields").optional(),
  jobTitle: z.string().max(120).optional(),
  location: z.string().max(120).optional(),
  phoneNumber: z
    .string()
    .regex(/^$|^[+0-9 ()-]{5,30}$/, "validation.phone")
    .optional(),
  website: z
    .string()
    .regex(/^$|^https?:\/\/\S+$/, "validation.website")
    .max(255)
    .optional(),
  birthDate: z.string().optional(),
});

export const updateUserSchema = z.object({
  id: z.string().min(1),
  email: z.string().optional(),
  displayName: z.string().min(1, "validation.nameRequired").max(120),
  role: z.string().min(1, "validation.chooseRole"),
  status: z.enum(["ACTIVE", "INACTIVE"]),
  description: z.string().max(500, "validation.correctFields").optional(),
  jobTitle: z.string().max(120).optional(),
  location: z.string().max(120).optional(),
  phoneNumber: z
    .string()
    .regex(/^$|^[+0-9 ()-]{5,30}$/, "validation.phone")
    .optional(),
  website: z
    .string()
    .regex(/^$|^https?:\/\/\S+$/, "validation.website")
    .max(255)
    .optional(),
  birthDate: z.string().optional(),
});

export type UserFormData = {
  id?: string;
  email: string;
  displayName: string;
  password?: string;
  role: string;
  status?: "ACTIVE" | "INACTIVE";
  description?: string;
  jobTitle?: string;
  location?: string;
  phoneNumber?: string;
  website?: string;
  birthDate?: string;
};
