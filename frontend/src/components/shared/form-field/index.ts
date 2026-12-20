// components/shared/form/index.ts
import { Control, FieldError, FieldValues, Path } from "react-hook-form";

export interface BaseFieldProps<T extends FieldValues = FieldValues> {
  name: Path<T>;
  label: string;
  control: Control<T>;
  error?: FieldError;
  disabled?: boolean;
  required?: boolean;
  className?: string;
}

export interface TextFieldProps<T extends FieldValues = FieldValues>
  extends BaseFieldProps<T> {
  type?:
    | "text"
    | "email"
    | "tel"
    | "password"
    | "number"
    | "datetime-local"
    | "url";
  placeholder?: string;
}

export interface PasswordFieldProps<T extends FieldValues = FieldValues>
  extends BaseFieldProps<T> {
  placeholder?: string;
  showPassword?: boolean;
  autoComplete?: string;
  onTogglePassword?: () => void;
}

export interface SelectFieldProps<T extends FieldValues = FieldValues>
  extends BaseFieldProps<T> {
  options: Array<{ value: string; label: string }>;
  placeholder?: string;
  onValueChange?: (value: string) => void;
}

export { TextField } from "./text-field";
export { PasswordField } from "./password-field";
export { DateField } from "./date-field";
export { TextareaField } from "./text-area-field";
export { SelectField } from "./select-field";
export { CheckboxField } from "./checkbox-field";
export { NumberField } from "./number-field";
export { FormHeader } from "./form-header";
export { FormBody } from "./form-body";
export { FormFooter } from "./form-footer";
export { CancelButton } from "./cancel-button";
export { SubmitButton } from "./submid-button";

export interface TextareaFieldProps<T extends FieldValues = FieldValues>
  extends BaseFieldProps<T> {
  placeholder?: string;
  rows?: number;
}
