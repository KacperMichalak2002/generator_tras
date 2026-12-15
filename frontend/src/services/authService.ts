import { apiClient } from "../api/apiClient";
import type { AuthResponse, User } from "../types/user";
import { toApiError } from "../utils/apiError";

export type LoginInput = {
  email: string;
  password: string;
};

export type RegisterInput = LoginInput & {
  name: string;
};

export async function login(input: LoginInput): Promise<AuthResponse> {
  try {
    const { data } = await apiClient.post<AuthResponse>("/auth/login", input);
    return data;
  } catch (error) {
    throw toApiError(error);
  }
}

export async function register(input: RegisterInput): Promise<AuthResponse> {
  try {
    const { data } = await apiClient.post<AuthResponse>(
      "/auth/register",
      input,
    );
    return data;
  } catch (error) {
    throw toApiError(error);
  }
}

export async function getMe(): Promise<User> {
  try {
    const { data } = await apiClient.get<User>("/me");
    return data;
  } catch (error) {
    throw toApiError(error);
  }
}

export async function deleteAccount(): Promise<void> {
  try {
    await apiClient.delete("/me");
  } catch (error) {
    throw toApiError(error);
  }
}
