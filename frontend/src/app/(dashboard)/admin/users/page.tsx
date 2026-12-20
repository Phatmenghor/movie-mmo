"use client";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";
import { useInitialLoading } from "@/hooks/use-initial-loading";

import { useMemo } from "react";
import { Plus } from "lucide-react";
import { ROUTES } from "@/constants/app-routes/routes";
import { STATUS_FILTER } from "@/constants/filters";
import { useI18n } from "@/context/i18n-provider";
import { useRoles } from "@/redux/features/users/hooks/use-roles";
import { CardHeaderSection } from "@/components/layout/card-header-section";
import { CustomSelect } from "@/components/shared/common/custom-select";
import { DataTableWithPagination } from "@/components/shared/common/data-table";
import { DeleteConfirmationModal } from "@/components/shared/modal/delete-confirmation-modal";
import { USER_DEFAULT_FILTERS } from "@/redux/features/users/store/slice/users-slice";
import { useCrudListPage } from "@/redux/store/use-crud-list-page";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { useUsersState } from "@/redux/features/users/store/state/users-state";
import {
  deleteUserService,
  fetchAllUsersService,
} from "@/redux/features/users/store/thunks/users-thunks";
import {
  hydrateFilters,
  setFilters,
  setPageNo,
  setPageSize,
  setSearchFilter,
} from "@/redux/features/users/store/slice/users-slice";
import { usersTableColumns } from "@/components/tables/users-table";
import { AdminUserResponseModel } from "@/redux/features/users/store/models/response/users-response";
import { UserFilters } from "@/redux/features/users/store/models/type/users-type";
import UserModal from "@/redux/features/users/components/user-modal";
import { ResetPasswordModal } from "@/redux/features/users/components/reset-password-modal";
import { UserDetailModal } from "@/redux/features/users/components/user-detail-modal";

export default function UsersPage() {
  const {
    data,
    content,
    isLoading,
    filters,
    operations,
    pagination,
    dispatch,
  } = useUsersState();
  const { currentUser } = useAuthState();
  const { roleFilterOptions } = useRoles();
  const { t, formatDate } = useI18n();
  const authOptions = useMemo(
    () => [
      { value: "ALL", label: t("signIn.filterAll") },
      { value: "LOCAL", label: t("signIn.email") },
    ],
    [t],
  );

  const page = useCrudListPage<AdminUserResponseModel, UserFilters>({
    filters,
    defaults: USER_DEFAULT_FILTERS,
    hydrateFilters,
    pagination,
    contentLength: content.length,
    items: content,
    loading: isLoading,
    dispatch,
    setPageNo,
    fetchList: (f, search, sort) =>
      dispatch(
        fetchAllUsersService({
          search,
          pageNo: f.pageNo,
          pageSize: f.pageSize,
          role: f.role === "ALL" ? undefined : f.role,
          status: f.status === "ALL" ? undefined : f.status,
          authProvider: f.authProvider === "ALL" ? undefined : f.authProvider,
          ...sort,
        }),
      ),
    remove: (id) => dispatch(deleteUserService(id)).unwrap(),
    itemLabel: (u) => u.displayName,
    entityName: t("common.user"),
  });

  const viewing =
    page.ui.action === "view"
      ? (content.find((u) => u.id === page.ui.id) ?? null)
      : null;
  const resetting =
    page.ui.action === "resetPassword"
      ? (content.find((u) => u.id === page.ui.id) ?? null)
      : null;

  const columns = useMemo(
    () =>
      usersTableColumns({
        data,
        t,
        formatDate,
        currentUserId: currentUser?.id,
        handlers: {
          handleEdit: page.handlers.openEdit,
          handleDelete: page.handlers.openDelete,
          handleResetPassword: (u) =>
            page.handlers.openAction("resetPassword", u.id),
        },
      }),
    [data, currentUser?.id, page.handlers, t, formatDate],
  );

  const initialLoading = useInitialLoading(isLoading);
  if (initialLoading) return <PageSkeleton />;

  return (
    <div className="flex flex-1 flex-col gap-4 px-2">
      <div className="space-y-4">
        <CardHeaderSection
          breadcrumbs={[
            { label: t("navigation.dashboard"), href: ROUTES.DASHBOARD.INDEX },
            { label: t("users.title"), href: "" },
          ]}
          title={t("users.title")}
          searchValue={filters.search}
          searchPlaceholder={t("users.search")}
          buttonTooltip={t("users.createTooltip")}
          buttonIcon={<Plus className="w-3 h-3" />}
          buttonText={t("common.new")}
          onSearchChange={(e) => dispatch(setSearchFilter(e.target.value))}
          {...page.headerProps}
          openModal={page.handlers.openCreate}
          customSelect={
            <>
              <CustomSelect
                label={t("roles.role")}
                options={roleFilterOptions}
                value={filters.role}
                onValueChange={(v) => dispatch(setFilters({ role: v }))}
              />
              <CustomSelect
                label={t("common.status")}
                options={STATUS_FILTER.map((option) => ({
                  ...option,
                  label: t(
                    option.value === "ALL"
                      ? "users.allStatuses"
                      : option.value === "ACTIVE"
                        ? "common.active"
                        : "common.inactive",
                  ),
                }))}
                value={filters.status}
                onValueChange={(v) => dispatch(setFilters({ status: v }))}
              />
              <CustomSelect
                label={t("signIn.filterLabel")}
                options={authOptions}
                value={filters.authProvider}
                onValueChange={(v) => dispatch(setFilters({ authProvider: v }))}
              />
            </>
          }
        />
        <DataTableWithPagination
          tableTitle={t("users.title")}
          totalElements={pagination.totalElements}
          data={content}
          columns={columns}
          loading={isLoading}
          emptyMessage={t("users.empty")}
          getRowKey={(u) => u.id}
          pageSize={filters.pageSize}
          onPageSizeChange={(n) => dispatch(setPageSize(n))}
          currentPage={filters.pageNo}
          totalPages={pagination.totalPages}
          onPageChange={page.handlePageChange}
          onView={(u) => page.handlers.openAction("view", u.id)}
          {...page.sortProps}
        />
      </div>

      <UserDetailModal
        user={viewing}
        onClose={page.handlers.closeAction}
        onEdit={(u) => page.handlers.openEdit(u)}
      />
      <ResetPasswordModal
        user={resetting}
        onClose={page.handlers.closeAction}
      />
      <UserModal
        isOpen={page.modal.isOpen}
        onClose={page.handlers.closeModal}
        userId={page.modal.id}
        mode={page.modal.mode}
      />
      <DeleteConfirmationModal
        isOpen={page.del.isOpen}
        onClose={page.handlers.closeDelete}
        onDelete={page.confirmDelete}
        title={t("users.delete")}
        description={t("users.deleteHint")}
        itemName={page.del.item?.email}
        isSubmitting={page.isDeleting || operations.isDeleting}
      />
    </div>
  );
}
