/* Dynamic roles from /api/v1/admin/roles: list + create / update / delete. */
"use client";

import { useI18n } from "@/context/i18n-provider";
import { useCallback, useEffect, useMemo, useState } from "react";
import { apiDelete, apiGet, apiPost, apiPut } from "@/utils/axios/api";

export interface RoleModel {
  id: string;
  code: string;
  name: string;
  description: string;
  userCount: number;
  createdAt?: string;
  updatedAt?: string;
  createdBy?: string | null;
  updatedBy?: string | null;
}

export interface RolePayload {
  code?: string;
  name: string;
  description?: string;
}

const BASE = "/api/v1/admin/roles";

export function useRoles() {
  const { t } = useI18n();
  const [roles, setRoles] = useState<RoleModel[]>([]);
  const [isLoading, setIsLoading] = useState(true);

  const refresh = useCallback(async () => {
    try {
      setRoles(await apiGet<RoleModel[]>(BASE));
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    refresh().catch(() => setIsLoading(false));
  }, [refresh]);

  const createRole = async (payload: RolePayload) => {
    await apiPost<RoleModel, RolePayload>(BASE, payload);
    await refresh();
  };
  const updateRole = async (id: string, payload: RolePayload) => {
    await apiPut<RoleModel, RolePayload>(`${BASE}/${id}`, payload);
    await refresh();
  };
  const deleteRole = async (id: string) => {
    await apiDelete<RoleModel>(`${BASE}/${id}`);
    await refresh();
  };

  const roleOptions = useMemo(
    () =>
      roles.map((r) => ({
        value: r.code,
        label: ["ADMIN", "EDITOR"].includes(r.code)
          ? t("roles.builtin." + r.code)
          : r.name,
      })),
    [roles, t],
  );
  const roleFilterOptions = useMemo(
    () => [{ value: "ALL", label: t("roles.all") }, ...roleOptions],
    [roleOptions, t],
  );

  return {
    roles,
    roleOptions,
    roleFilterOptions,
    isLoading,
    refresh,
    createRole,
    updateRole,
    deleteRole,
  };
}
