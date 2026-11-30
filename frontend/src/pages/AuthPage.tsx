import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
  faRightToBracket,
  faUserPlus,
} from "@fortawesome/free-solid-svg-icons";
import type { SubmitEvent } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router";
import PageLayout from "../components/layout/PageLayout/PageLayout";
import { useAuthStore } from "../stores/authStore";

type AuthPageProps = {
  mode: "login" | "register";
};

const field = "flex flex-col gap-1.5 text-sm font-semibold";
const input =
  "rounded-lg border border-line px-3 py-2 font-normal outline-primary focus:outline-2";

function AuthPage({ mode }: AuthPageProps) {
  const user = useAuthStore((s) => s.user);
  const login = useAuthStore((s) => s.login);
  const register = useAuthStore((s) => s.register);
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from ?? "/";
  const isLogin = mode === "login";

  if (user) return <Navigate to="/" replace />;

  function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const email = String(data.get("email"));

    if (isLogin) login(email);
    else register(String(data.get("name") ?? ""), email);

    navigate(from, { replace: true });
  }

  return (
    <PageLayout title={isLogin ? "Logowanie" : "Załóż konto"}>
      <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
        {!isLogin && (
          <label className={field}>
            Nazwa
            <input name="name" autoComplete="name" required className={input} />
          </label>
        )}
        <label className={field}>
          E-mail
          <input
            name="email"
            type="email"
            autoComplete="email"
            required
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
            className={input}
          />
        </label>

        <button
          type="submit"
          className="flex cursor-pointer items-center justify-center gap-2 rounded-full bg-primary p-3 font-semibold text-white hover:bg-primary-hover"
        >
          <FontAwesomeIcon icon={isLogin ? faRightToBracket : faUserPlus} />
          {isLogin ? "Zaloguj się" : "Załóż konto"}
        </button>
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
