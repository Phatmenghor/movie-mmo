// utils/apiWrapper.ts
import { createAsyncThunk } from "@reduxjs/toolkit";
import { getErrorMessage } from "@/lib/errors";

export const createApiThunk = <
  ReturnType,
  ArgType = void,
  RawType = ReturnType,
>(
  typePrefix: string,
  apiCall: (arg: ArgType) => Promise<RawType>,
  options?: {
    transformResponse?: (data: RawType) => ReturnType;
    logError?: boolean;
  },
) => {
  return createAsyncThunk<ReturnType, ArgType>(
    typePrefix,
    async (arg, { rejectWithValue }) => {
      try {
        const response = await apiCall(arg);
        return options?.transformResponse
          ? options.transformResponse(response)
          : (response as unknown as ReturnType);
      } catch (error: unknown) {
        // one friendly message for every kind of failure (see lib/errors.ts)
        return rejectWithValue(getErrorMessage(error));
      }
    },
  );
};
