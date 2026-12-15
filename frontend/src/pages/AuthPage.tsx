import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
  faRightToBracket,
  faUserPlus,
} from "@fortawesome/free-solid-svg-icons";
import type { SubmitEvent } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router";
import PageLayout from "../components/layout/PageLayout/PageLayout";
import useLogin from "../hooks/useLogin";
import useRegister from "../hooks/useRegister";
import { useAuthStore } from "../stores/authStore";

type AuthPageProps = {
  mode: "login" | "register";
};

const field = "flex flex-col gap-1.5 text-sm font-semibold";
const input =
  "rounded-lg border border-line px-3 py-2 font-normal outline-primary focus:outline-2";

function AuthPage({ mode }: AuthPageProps) {
  const user = useAuthStore((s) => s.user);
  const loginMutation = useLogin();
  const registerMutation = useRegister();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from ?? "/";
  const isLogin = mode === "login";
  const mutation = isLogin ? loginMutation : registerMutation;

  if (user) return <Navigate to={from} replace />;

  function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const email = String(data.get("email"));
    const password = String(data.get("password"));
    const onSuccess = () => navigate(from, { replace: true });

    if (isLogin) loginMutation.mutate({ email, password }, { onSuccess });
    else
      registerMutation.mutate(
        { name: String(data.get("name") ?? ""), email, password },
        { onSuccess },
      );
  }

  return (
    <PageLayout title={isLogin ? "Logowanie" : "Załóż konto"}>
      <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
        {!isLogin && (
          <label className={field}>
            Nazwa
            <input
              name="name"
              autoComplete="name"
              required
              maxLength={100}
              className={input}
            />
          </label>
        )}
        <label className={field}>
          E-mail
          <input
            name="email"
            type="email"
            autoComplete="email"
            required
            maxLength={254}
            className={input}
          />
        </label>
        <label className={field}>
          Hasło
          <input
            name="password"
            type="password"
            autoComplete={isLogin ? "current-password" : "new-password"}
            required
            minLength={isLogin ? undefined : 8}
            maxLength={72}
            className={input}
          />
          {!isLogin && (
            <small className="font-normal text-muted">
              Co najmniej 8 znaków
            </small>
          )}
        </label>

        <button
          type="submit"
          disabled={mutation.isPending}
          className="flex cursor-pointer items-center justify-center gap-2 rounded-full bg-primary p-3 font-semibold text-white hover:bg-primary-hover disabled:cursor-wait disabled:opacity-60"
        >
          <FontAwesomeIcon icon={isLogin ? faRightToBracket : faUserPlus} />
          {mutation.isPending
            ? isLogin
              ? "Logowanie…"
              : "Zakładanie konta…"
            : isLogin
              ? "Zaloguj się"
              : "Załóż konto"}
        </button>

        {mutation.error && (
          <p role="alert" className="text-sm text-red-600">
            {mutation.error.message}
          </p>
        )}
      </form>

      <p className="mt-4 text-center text-sm">
        {isLogin ? "Nie masz konta? " : "Masz już konto? "}
        <Link
          to={isLogin ? "/rejestracja" : "/logowanie"}
          state={location.state}
          className="font-semibold text-primary hover:underline"
        >
          {isLogin ? "Załóż konto" : "Zaloguj się"}
        </Link>
      </p>
    </PageLayout>
  );
}

export default AuthPage;
