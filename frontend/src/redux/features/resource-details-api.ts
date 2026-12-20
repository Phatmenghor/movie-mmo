import { createApi, type BaseQueryFn } from "@reduxjs/toolkit/query/react";

import type { Category, Group, Movie, MovieType } from "@/catalog";
import { getErrorMessage } from "@/lib/errors";
import { apiGet } from "@/utils/axios/api";

import type { Media, Provider } from "./resource-details-models";
import type { RoleModel } from "./users/hooks/use-roles";

const getDetail: BaseQueryFn<string, unknown, { message: string }> = async (
  url,
  { signal },
) => {
  try {
    return { data: await apiGet(url, signal) };
  } catch (error) {
    return { error: { message: getErrorMessage(error) } };
  }
};

export const resourceDetailsApi = createApi({
  reducerPath: "resourceDetailsApi",
  baseQuery: getDetail,
  tagTypes: ["ResourceDetail"],
  endpoints: (builder) => ({
    getRoleById: builder.query<RoleModel, string>({
      query: (id) => `/api/v1/admin/roles/${encodeURIComponent(id)}`,
      providesTags: ["ResourceDetail"],
    }),
    getMovieById: builder.query<Movie, number>({
      query: (id) => `/api/v1/admin/movies/${id}`,
      providesTags: ["ResourceDetail"],
    }),
    getCategoryById: builder.query<Category, number>({
      query: (id) => `/api/v1/admin/categories/${id}`,
      providesTags: ["ResourceDetail"],
    }),
    getMovieTypeById: builder.query<MovieType, number>({
      query: (id) => `/api/v1/admin/movie-types/${id}`,
      providesTags: ["ResourceDetail"],
    }),
    getGroupById: builder.query<Group, number>({
      query: (id) => `/api/v1/admin/groups/${id}`,
      providesTags: ["ResourceDetail"],
    }),
    getProviderById: builder.query<Provider, number>({
      query: (id) => `/api/v1/admin/providers/${id}`,
      providesTags: ["ResourceDetail"],
    }),
    getMediaById: builder.query<Media, string>({
      query: (id) => `/api/v1/media/${encodeURIComponent(id)}`,
      providesTags: ["ResourceDetail"],
    }),
  }),
});

export const {
  useGetRoleByIdQuery,
  useGetMovieByIdQuery,
  useGetCategoryByIdQuery,
  useGetMovieTypeByIdQuery,
  useGetGroupByIdQuery,
  useGetProviderByIdQuery,
  useGetMediaByIdQuery,
} = resourceDetailsApi;
