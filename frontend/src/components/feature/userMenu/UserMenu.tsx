import {
  faArrowRightFromBracket,
  faRightToBracket,
  faRoute,
  faUser,
  faUserPlus,
  type IconDefinition,
} from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
  useEffect,
  useId,
  useRef,
  useState,
  type FocusEvent,
  type ReactNode,
} from "react";
import { Link } from "react-router";
import { useAuthStore } from "../../../stores/authStore";
import Avatar from "./Avatar";

const item =
  "flex w-full cursor-pointer items-center gap-3 px-4 py-2.5 text-left hover:bg-primary-soft hover:text-primary focus-visible:bg-primary-soft focus-visible:text-primary focus-visible:outline-hidden";

type MenuLinkProps = {
  to: string;
  icon: IconDefinition;
  onSelect: () => void;
  children: ReactNode;
};

function MenuLink({ to, icon, onSelect, children }: MenuLinkProps) {
  return (
    <li>
      <Link to={to} className={item} onClick={onSelect}>
        <FontAwesomeIcon icon={icon} className="text-muted" />
        {children}
      </Link>
    </li>
  );
}

function UserMenu() {
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const buttonRef = useRef<HTMLButtonElement>(null);
  const menuId = useId();

  useEffect(() => {
    if (!open) return;

    function onPointerDown(e: PointerEvent) {
      if (!rootRef.current?.contains(e.target as Node)) setOpen(false);
    }
    function onKeyDown(e: KeyboardEvent) {
      if (e.key === "Escape") {
        setOpen(false);
        buttonRef.current?.focus();
      }
    }

    document.addEventListener("pointerdown", onPointerDown);
    document.addEventListener("keydown", onKeyDown);
    return () => {
      document.removeEventListener("pointerdown", onPointerDown);
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  const close = () => setOpen(false);

  function handleLogout() {
    close();
    logout();
    buttonRef.current?.focus();
  }

  function handleBlur(e: FocusEvent<HTMLDivElement>) {
    const next = e.relatedTarget;
    if (next && !e.currentTarget.contains(next)) close();
  }

  return (
    <div
      ref={rootRef}
      onBlur={handleBlur}
      className="absolute top-4 right-4 z-20"
    >
      <button
        ref={buttonRef}
        type="button"
        onClick={() => setOpen((o) => !o)}
        aria-expanded={open}
        aria-controls={open ? menuId : undefined}
        aria-label={user ? `Konto: ${user.name}` : "Konto"}
        className="grid size-10 cursor-pointer place-items-center rounded-full bg-white text-muted shadow-lg hover:text-primary"
      >
        {user ? <Avatar name={user.name} /> : <FontAwesomeIcon icon={faUser} />}
      </button>

      {open && (
        <div
          id={menuId}
          className="absolute top-full right-0 mt-2 w-64 max-w-[calc(100vw-2rem)] overflow-hidden rounded-2xl bg-white py-2 shadow-lg"
        >
          {user ? (
            <>
              <div className="flex items-center gap-3 border-b border-line px-4 pt-1 pb-3">
                <Avatar name={user.name} />
                <div className="min-w-0">
                  <p className="truncate font-semibold">{user.name}</p>
                  <p className="truncate text-sm text-muted">{user.email}</p>
                </div>
              </div>
              <ul className="py-1">
                <MenuLink to="/profil" icon={faUser} onSelect={close}>
                  Mój profil
                </MenuLink>
                <MenuLink to="/trasy" icon={faRoute} onSelect={close}>
                  Zapisane trasy
                </MenuLink>
              </ul>
              <div className="border-t border-line pt-1">
                <button type="button" className={item} onClick={handleLogout}>
                  <FontAwesomeIcon
                    icon={faArrowRightFromBracket}
                    className="text-muted"
                  />
                  Wyloguj
                </button>
              </div>
            </>
          ) : (
            <ul>
              <MenuLink
                to="/logowanie"
                icon={faRightToBracket}
                onSelect={close}
              >
                Zaloguj się
              </MenuLink>
              <MenuLink to="/rejestracja" icon={faUserPlus} onSelect={close}>
                Załóż konto
              </MenuLink>
            </ul>
          )}
        </div>
      )}
    </div>
  );
}

export default UserMenu;
