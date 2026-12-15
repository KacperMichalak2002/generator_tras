import { isAxiosError, type AxiosError } from "axios";

const NO_RESPONSE = "Brak odpowiedzi serwera. Czy backend jest uruchomiony?";
const TIMEOUT = "Serwer nie odpowiedział na czas. Spróbuj ponownie.";
const TIMEOUT_CODES = ["ECONNABORTED", "ETIMEDOUT"];

function messageWithoutDetail(error: AxiosError): string {
  const status = error.response?.status;
  if (status === undefined) {
    return TIMEOUT_CODES.includes(error.code ?? "") ? TIMEOUT : NO_RESPONSE;
  }
  if (status >= 500) return NO_RESPONSE;
  return `Nieoczekiwana odpowiedź serwera (kod ${status})`;
}

export function toApiError(error: unknown): Error {
  if (isAxiosError(error)) {
    const detail = error.response?.data?.detail;
    return new Error(
      typeof detail === "string" ? detail : messageWithoutDetail(error),
    );
  }
  return error instanceof Error ? error : new Error(String(error));
}
