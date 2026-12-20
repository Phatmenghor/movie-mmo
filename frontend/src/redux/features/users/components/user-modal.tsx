"use client";

import { useOptionalI18n } from "@/context/i18n-provider";
import { useEffect } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { ModalMode } from "@/constants/app-resource/status/status";
import { STATUS_OPTIONS } from "@/constants/filters";
import { useRoles } from "../hooks/use-roles";
import { DEFAULT_USER_ROLE } from "@/lib/access";
import { EntityFormModal } from "@/components/shared/modal/entity-form-modal";
import { TextField } from "@/components/shared/form-field/text-field";
import { PasswordField } from "@/components/shared/form-field/password-field";
import { SelectField } from "@/components/shared/form-field/select-field";
import { DateField } from "@/components/shared/form-field/date-field";
import { TextareaField } from "@/components/shared/form-field/text-area-field";
import { showToast } from "@/components/shared/common/show-toast";
import { getFieldError } from "@/utils/common/get-field-error";
import { useAppDispatch, useAppSelector } from "@/redux/store";
import {
  UserFormData,
  createUserSchema,
  updateUserSchema,
} from "../store/models/schema/users-schema";
import {
  createUserService,
  fetchUserByIdService,
  updateUserService,
} from "../store/thunks/users-thunks";
import { clearError, clearSelected } from "../store/slice/users-slice";
import {
  selectError,
  selectIsFetchingDetail,
  selectOperations,
} from "../store/selectors/users-selector";

type Props = {
  mode: ModalMode;
  userId?: string;
  onClose: () => void;
  isOpen: boolean;
};

const EMPTY: UserFormData = {
  email: "",
  displayName: "",
  password: "",
  role: "",
  jobTitle: "",
  location: "",
  phoneNumber: "",
  birthDate: "",
  website: "",
  description: "",
};

function Section({
  title,
  children,
}: {
  title: string;
  children: React.ReactNode;
}) {
  return (
    <section className="space-y-3">
      <h3 className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
        {title}
      </h3>
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">{children}</div>
    </section>
  );
}

export default function UserModal({ isOpen, onClose, userId, mode }: Props) {
  const { t } = useOptionalI18n();
  const isCreate = mode === ModalMode.CREATE_MODE;
  const dispatch = useAppDispatch();
  const { roleOptions, roles } = useRoles();
  const defaultRole =
    roles.find((r) => r.code === DEFAULT_USER_ROLE)?.code ?? "";
  const { isCreating, isUpdating } = useAppSelector(selectOperations);
  const isFetchingDetail = useAppSelector(selectIsFetchingDetail);
  const reduxError = useAppSelector(selectError);

  const {
    control,
    handleSubmit,
    reset,
    formState: { errors, isDirty },
  } = useForm<UserFormData>({
    resolver: zodResolver(
      isCreate ? createUserSchema : updateUserSchema,
    ) as never,
    defaultValues: EMPTY,
    mode: "onChange",
  });

  useEffect(() => {
    if (!isOpen) return;
    dispatch(clearError());
    if (isCreate) {
      reset({ ...EMPTY, role: defaultRole });
      return;
    }
    if (!userId) return;
    dispatch(fetchUserByIdService(userId))
      .unwrap()
      .then((u) =>
        reset({
          id: u.id,
          email: u.email,
          displayName: u.displayName,
          role: u.role,
          status: u.status,
          jobTitle: u.jobTitle ?? "",
          location: u.location ?? "",
          phoneNumber: u.phoneNumber ?? "",
          birthDate: u.birthDate ?? "",
          website: u.website ?? "",
          description: u.description ?? "",
        }),
      )
      .catch(() => undefined);
  }, [isOpen, isCreate, userId, reset, dispatch, defaultRole]);

  const handleClose = () => {
    reset(EMPTY);
    dispatch(clearError());
    dispatch(clearSelected());
    onClose();
  };

  const onSubmit = async (data: UserFormData) => {
    const profile = {
      jobTitle: data.jobTitle ?? "",
      location: data.location ?? "",
      phoneNumber: data.phoneNumber ?? "",
      website: data.website ?? "",
      description: data.description ?? "",
      birthDate: data.birthDate || undefined,
    };
    try {
      if (isCreate) {
        await dispatch(
          createUserService({
            email: data.email,
            displayName: data.displayName,
            password: data.password ?? "",
            role: data.role,
            ...profile,
          }),
        ).unwrap();
        showToast.success(t("notifications.saved"));
      } else {
        await dispatch(
          updateUserService({
            userId: data.id!,
            userData: {
              displayName: data.displayName,
              role: data.role,
              status: data.status,
              ...profile,
            },
          }),
        ).unwrap();
        showToast.success(t("notifications.saved"));
      }
      handleClose();
    } catch (error) {
      showToast.error((error as string) || t("errors.requestFailed"));
    }
  };

  const busy = isCreate ? isCreating : isUpdating;
  const err = (name: keyof UserFormData) =>
    getFieldError(errors[name] as never);

  return (
    <EntityFormModal
      isOpen={isOpen}
      onClose={handleClose}
      isCreate={isCreate}
      entityName={t("users.entity")}
      isSubmitting={busy}
      isDirty={isDirty}
      isFetchingDetail={isFetchingDetail}
      error={reduxError}
      onSubmit={handleSubmit(onSubmit)}
      className="max-w-3xl"
    >
      <div className="space-y-6">
        <Section title={t("common.account")}>
          <TextField
            control={control}
            name="email"
            label={t("authentication.email")}
            type="email"
            disabled={busy || !isCreate}
            required
            error={err("email")}
          />
          <TextField
            control={control}
            name="displayName"
            label={t("common.name")}
            disabled={busy}
            required
            error={err("displayName")}
          />
          {isCreate && (
            <PasswordField
              control={control}
              name="password"
              label={t("authentication.password")}
              disabled={busy}
              required
              error={err("password")}
            />
          )}
          <SelectField
            control={control}
            name="role"
            label={t("roles.role")}
            placeholder={t("users.selectRole")}
            options={roleOptions}
            disabled={busy}
            required
            error={err("role")}
          />
          {!isCreate && (
            <SelectField
              control={control}
              name="status"
              label={t("common.status")}
              placeholder={t("users.selectStatus")}
              options={STATUS_OPTIONS.map((option) => ({
                ...option,
                label: t(
                  option.value === "ACTIVE"
                    ? "common.active"
                    : "common.inactive",
                ),
              }))}
              disabled={busy}
              error={err("status")}
            />
          )}
        </Section>

        <Section title={t("profile.title")}>
          <TextField
            control={control}
            name="jobTitle"
            label={t("profile.jobTitle")}
            placeholder={t("profile.enterJobTitle")}
            disabled={busy}
            error={err("jobTitle")}
          />
          <TextField
            control={control}
            name="location"
            label={t("profile.location")}
            placeholder={t("profile.enterLocation")}
            disabled={busy}
            error={err("location")}
          />
          <TextField
            control={control}
            name="phoneNumber"
            label={t("profile.phone")}
            type="tel"
            placeholder={t("profile.enterPhone")}
            disabled={busy}
            error={err("phoneNumber")}
          />
          <DateField
            control={control}
            name="birthDate"
            label={t("profile.birthday")}
            max={new Date().toISOString().slice(0, 10)}
            disabled={busy}
            error={err("birthDate")}
          />
          <TextField
            control={control}
            name="website"
            label={t("profile.website")}
            type="url"
            placeholder={t("profile.enterWebsite")}
            disabled={busy}
            error={err("website")}
            className="md:col-span-2"
          />
          <TextareaField
            control={control}
            name="description"
            label={t("common.description")}
            rows={3}
            placeholder={t("common.enterDescription")}
            disabled={busy}
            error={err("description")}
            className="md:col-span-2"
          />
        </Section>
      </div>
    </EntityFormModal>
  );
}
