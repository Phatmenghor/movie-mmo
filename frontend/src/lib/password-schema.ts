import { z } from "zod";

export const passwordSchema = z
  .string()
  .refine(
    (value) =>
      Array.from(value).length >= 6 &&
      new TextEncoder().encode(value).length <= 72,
    "validation.passwordLength",
  );
