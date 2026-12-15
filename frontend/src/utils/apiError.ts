import { isAxiosError } from "axios";

const NO_RESPONSE = "Brak odpowiedzi serwera. Czy backend jest uruchomiony?";

export function toApiError(error: unknown): Error {
  if (isAxiosError(error)) {
    const detail = error.response?.data?.detail;
    return new Error(typeof detail === "string" ? detail : NO_RESPONSE);
  }
  return error instanceof Error ? error : new Error(String(error));
}
