/* ==========================================================================
   Centralized Custom Component Barrel (@/components/custom)
   ========================================================================== */

/* Core UI Primitives */
export { AppButton, type AppButtonProps } from "./app-button";
export {
  AppCard,
  AppCardContent,
  AppCardDescription,
  AppCardFooter,
  AppCardHeader,
  AppCardTitle,
} from "./app-card";
export { AppInput, type AppInputProps } from "./app-input";
export {
  AppSelect,
  type AppSelectProps,
  type AppSelectOption,
} from "./app-select";
export { AppBadge } from "./app-badge";
export {
  AppMultiSelect,
  type AppMultiSelectProps,
  type AppMultiSelectOption,
} from "./app-multi-select";
export {
  AppCheckboxField,
  type AppCheckboxFieldProps,
} from "./app-checkbox-field";
export { AppDatePicker, type AppDatePickerProps } from "./app-date-picker";
export { AppTextarea, type AppTextareaProps } from "./app-textarea";
export {
  AppCombobox,
  type ComboboxOption,
  type AppComboboxProps,
} from "./app-combobox";
export {
  AppSkeleton,
  AppCardSkeleton,
  AppGridSkeleton,
  ToolCardSkeleton,
  ToolGridSkeleton,
  CategoryGridSkeleton,
  HeroSkeleton,
  ToolWorkspaceSkeleton,
  ToolResultSkeleton,
  AccountPageSkeleton,
} from "./app-skeleton";
export { AppProgress } from "./app-progress";
export {
  AppModal,
  AppModalBody,
  AppModalFooter,
  AppModalHeader,
  AppModalIcon,
  APP_MODAL_SIZES,
  type AppModalProps,
  type AppModalSize,
  type AppModalTone,
} from "./app-modal";
export { AppAlert, AppAlertTitle, AppAlertDescription } from "./app-alert";

/* Navigation, Media & Icons */
export { AppLink, type AppLinkProps } from "./app-link";
export { AppImage, type AppImageProps } from "./app-image";
export { AppIcon, type AppIconProps } from "./app-icon";
export { PageHeader, type PageHeaderProps } from "./app-page-header";
export {
  AppStatusPage,
  type AppStatusPageProps,
  type StatusPageArea,
  type StatusPageVariant,
} from "./app-status-page";
export { StatCard, type StatCardProps } from "./app-stat-card";

/* Action Buttons, Form Fields & Modals */
export { ActionButton, ConditionalActionButton } from "@/components/button";
export * from "@/components/shared/form-field";
export * from "@/components/shared/modal";

/* Site Blocks & Motion Primitives */
export { AuthCard } from "@/components/site/auth-card";
