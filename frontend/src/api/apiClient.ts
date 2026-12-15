import axios, { isAxiosError } from "axios";
import { useAuthStore } from "../stores/authStore";
import { isTokenExpired } from "../utils/jwt";

export const apiClient = axios.create({
  baseURL: "/api",
  timeout: 10_000,
  headers: { "Content-Type": "application/json" },
});

apiClient.interceptors.request.use((config) => {
  const { token, logout } = useAuthStore.getState();
  if (token && isTokenExpired(token)) {
    logout();
  } else if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

apiClient.interceptors.response.use(undefined, (error) => {
  const sentToken = isAxiosError(error) && error.config?.headers?.Authorization;
  if (sentToken && error.response?.status === 401) {
    useAuthStore.getState().logout();
  }
  return Promise.reject(error);
});
