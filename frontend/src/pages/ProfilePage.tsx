import {
  faArrowRightFromBracket,
  faRoute,
  faTrash,
} from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { Link, useNavigate } from "react-router";
import Avatar from "../components/feature/userMenu/Avatar";
import PageLayout from "../components/layout/PageLayout/PageLayout";
import useDeleteAccount from "../hooks/useDeleteAccount";
import useSavedRoutes from "../hooks/useSavedRoutes";
import { useAuthStore } from "../stores/authStore";

function ProfilePage() {
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);
  const navigate = useNavigate();
  const { data: routes } = useSavedRoutes();
  const deleteAccount = useDeleteAccount();

  if (!user) return null;

  function handleLogout() {
    navigate("/");
    logout();
  }

  function handleDeleteAccount() {
    const ok = window.confirm(
      "Na pewno usunąć konto? Wszystkie zapisane trasy też zostaną usunięte. Tego nie da się cofnąć.",
    );
    if (ok) deleteAccount.mutate(undefined, { onSuccess: handleLogout });
  }

  return (
    <PageLayout title="Mój profil">
      <div className="flex items-center gap-4">
        <Avatar name={user.name} className="size-16 text-2xl" />
        <div className="min-w-0">
          <p className="truncate text-lg font-semibold">{user.name}</p>
          <p className="truncate text-muted">{user.email}</p>
        </div>
      </div>

      <Link
        to="/trasy"
        className="mt-5 flex items-center gap-3 rounded-xl border border-line p-4 hover:border-primary hover:bg-primary-soft"
      >
        <FontAwesomeIcon icon={faRoute} className="text-primary" />
        <span className="flex-1 font-semibold">Zapisane trasy</span>
        <span className="text-muted">{routes ? routes.length : "…"}</span>
      </Link>

      <button
        type="button"
        onClick={handleLogout}
        className="mt-5 flex cursor-pointer items-center gap-2 rounded-full border border-line px-4 py-2 font-semibold hover:border-primary hover:text-primary"
      >
        <FontAwesomeIcon icon={faArrowRightFromBracket} />
        Wyloguj
      </button>

      <section className="mt-8 rounded-xl border border-red-200 p-4">
        <h2 className="font-semibold text-red-700">Usuń konto</h2>
        <p className="mt-1 text-sm text-muted">
          Usunięcie konta jest nieodwracalne i usuwa też wszystkie zapisane
          trasy.
        </p>
        <button
          type="button"
          onClick={handleDeleteAccount}
          disabled={deleteAccount.isPending}
          className="mt-3 flex cursor-pointer items-center gap-2 rounded-full bg-red-600 px-4 py-2 font-semibold text-white hover:bg-red-700 disabled:cursor-wait disabled:opacity-60"
        >
          <FontAwesomeIcon icon={faTrash} />
          {deleteAccount.isPending ? "Usuwanie…" : "Usuń konto"}
        </button>
        {deleteAccount.error && (
          <p role="alert" className="mt-3 text-sm text-red-600">
            {deleteAccount.error.message}
          </p>
        )}
      </section>
    </PageLayout>
  );
}

export default ProfilePage;
