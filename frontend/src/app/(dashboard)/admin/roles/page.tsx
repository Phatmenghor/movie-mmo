/* Roles: API search + New, table (# / view / edit / delete). */
"use client";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";
import { useInitialLoading } from "@/hooks/use-initial-loading";

import { useI18n } from "@/context/i18n-provider";
import { useMemo, useState } from "react";
import { Plus } from "lucide-react";
import { CardHeaderSection } from "@/components/layout/card-header-section";
import { DataTableWithPagination } from "@/components/shared/common/data-table";
import { DeleteConfirmationModal } from "@/components/shared/modal/delete-confirmation-modal";
import { showToast } from "@/components/shared/common/show-toast";
import { rolesTableColumns } from "@/components/tables";
import { ROUTES } from "@/constants/app-routes/routes";
import { useServerList } from "@/hooks/use-server-list";
import { getErrorMessage } from "@/lib/errors";
import { axiosClientWithAuth } from "@/utils/axios";
import type {
  RoleModel,
  RolePayload,
} from "@/redux/features/users/hooks/use-roles";
import RoleModal from "@/redux/features/users/components/role-modal";

const API = "/api/v1/admin/roles";

export default function AdminRolesPage() {
  const { t, formatDate } = useI18n();
  const list = useServerList<RoleModel>({ endpoint: `${API}/all` });
  const editing =
    list.ui.action === "edit"
      ? (list.items.find((r) => r.id === list.ui.id) ?? null)
      : null;
  const modalOpen = list.ui.action === "create" || !!editing;
  const [deleting, setDeleting] = useState<RoleModel | null>(null);

  const columns = useMemo(
    () =>
      rolesTableColumns({
        t,
        formatDate,
        onEdit: (r) => list.openAction("edit", r.id),
        onDelete: setDeleting,
      }),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [t, formatDate],
  );

  const save = async (payload: RolePayload, id?: string) => {
    if (id) await axiosClientWithAuth.put(`${API}/${id}`, payload);
    else await axiosClientWithAuth.post(API, payload);
    list.reload();
  };

  const initialLoading = useInitialLoading(list.loading);
  if (initialLoading) return <PageSkeleton />;

  return (
    <div className="flex flex-1 flex-col gap-4 px-2">
      <CardHeaderSection
        breadcrumbs={[
          { label: t("navigation.dashboard"), href: ROUTES.DASHBOARD.INDEX },
          { label: t("roles.title"), href: "" },
        ]}
        title={t("roles.title")}
        searchValue={list.search}
        searchPlaceholder={t("roles.search")}
        onSearchChange={(e) => list.setSearch(e.target.value)}
        buttonText={t("common.new")}
        buttonTooltip={t("roles.create")}
        buttonIcon={<Plus className="h-4 w-4" />}
        openModal={() => list.openAction("create")}
        {...list.headerProps}
      />
      <DataTableWithPagination
        tableTitle={t("roles.title")}
        totalElements={list.totalElements}
        data={list.items}
        columns={columns}
        loading={list.loading}
        emptyMessage={t("roles.empty")}
        getRowKey={(r) => r.id}
        currentPage={list.page}
        totalPages={list.totalPages}
        pageSize={list.pageSize}
        onPageSizeChange={list.setPageSize}
        onPageChange={list.setPage}
        viewKey={list.ui.action === "view" ? (list.ui.id ?? null) : null}
        onViewKeyChange={(k) =>
          k ? list.openAction("view", k) : list.closeAction()
        }
        onEditRow={(r) => list.openAction("edit", r.id)}
        {...list.sortProps}
      />
      <RoleModal
        isOpen={modalOpen}
        role={editing}
        onClose={list.closeAction}
        onSave={save}
      />
      <DeleteConfirmationModal
        isOpen={!!deleting}
        onClose={() => setDeleting(null)}
        title={t("roles.delete")}
        description={t("roles.deleteHint")}
        itemName={deleting?.name}
        onDelete={async () => {
          try {
            await axiosClientWithAuth.delete(`${API}/${deleting!.id}`);
            showToast.success(t("notifications.deleted"));
            list.reload();
          } catch (e) {
            showToast.error(getErrorMessage(e, "Could not delete role"));
          } finally {
            setDeleting(null);
          }
        }}
      />
    </div>
  );
}
