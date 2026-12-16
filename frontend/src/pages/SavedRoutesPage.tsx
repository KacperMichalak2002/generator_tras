import {
  faDownload,
  faMap,
  faPen,
  faRoute,
  faTrash,
  type IconDefinition,
} from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { useMemo, useState } from "react";
import { useNavigate } from "react-router";
import {
  VEHICLE_INFO,
  VEHICLES,
} from "../components/feature/routePanel/routeProfiles";
import PageLayout from "../components/layout/PageLayout/PageLayout";
import useDeleteRoute from "../hooks/useDeleteRoute";
import useDownloadGpx from "../hooks/useDownloadGpx";
import useProfiles from "../hooks/useProfiles";
import useRenameRoute from "../hooks/useRenameRoute";
import useSavedRoutes from "../hooks/useSavedRoutes";
import useShowSavedRoute from "../hooks/useShowSavedRoute";
import type { VehicleType } from "../types/route";
import type { SavedRoute } from "../types/savedRoute";

type Filter = "all" | VehicleType;
type Sort = "newest" | "oldest" | "shortest" | "longest";

const createdTime = (r: SavedRoute) => Date.parse(r.createdAt);

const SORTS: Record<
  Sort,
  { label: string; compare: (a: SavedRoute, b: SavedRoute) => number }
> = {
  newest: {
    label: "Najnowsze",
    compare: (a, b) => createdTime(b) - createdTime(a),
  },
  oldest: {
    label: "Najstarsze",
    compare: (a, b) => createdTime(a) - createdTime(b),
  },
  shortest: {
    label: "Najkrótsze",
    compare: (a, b) => a.distanceKm - b.distanceKm,
  },
  longest: {
    label: "Najdłuższe",
    compare: (a, b) => b.distanceKm - a.distanceKm,
  },
};

const FILTERS: { value: Filter; label: string }[] = [
  { value: "all", label: "Wszystkie" },
  ...VEHICLES.map((v) => ({ value: v, label: VEHICLE_INFO[v].label })),
];

const segmented = "flex overflow-hidden rounded-lg border border-line";
const segment =
  "flex-1 cursor-pointer bg-white px-3 py-2 not-first:border-l not-first:border-line aria-pressed:bg-primary-soft aria-pressed:font-semibold aria-pressed:text-primary";

const action =
  "flex cursor-pointer items-center gap-1.5 rounded-full border border-line px-3 py-1 text-sm hover:border-primary hover:text-primary disabled:cursor-not-allowed disabled:opacity-50";

type ActionButtonProps = {
  icon: IconDefinition;
  label: string;
  onClick: () => void;
  disabled: boolean;
};

function ActionButton({ icon, label, onClick, disabled }: ActionButtonProps) {
  return (
    <button
      type="button"
      className={action}
      onClick={onClick}
      disabled={disabled}
    >
      <FontAwesomeIcon icon={icon} />
      {label}
    </button>
  );
}

function SavedRoutesPage() {
  const [filter, setFilter] = useState<Filter>("all");
  const [sort, setSort] = useState<Sort>("newest");
  const { data, isPending, error } = useSavedRoutes();
  const profiles = useProfiles();
  const navigate = useNavigate();
  const showRoute = useShowSavedRoute();
  const renameRoute = useRenameRoute();
  const downloadGpx = useDownloadGpx();
  const deleteRoute = useDeleteRoute();
  const mutations = [showRoute, renameRoute, downloadGpx, deleteRoute];
  const actionError = mutations.find((m) => m.error)?.error;
  const busy = mutations.some((m) => m.isPending);

  function resetErrors() {
    mutations.forEach((m) => m.reset());
  }

  function handleShow(route: SavedRoute) {
    resetErrors();
    showRoute.mutate(route.id, { onSuccess: () => navigate("/") });
  }

  function handleRename(route: SavedRoute) {
    const name = window.prompt("Nowa nazwa trasy", route.name)?.trim();
    if (!name || name === route.name) return;
    resetErrors();
    renameRoute.mutate({ id: route.id, name });
  }

  function handleGpx(route: SavedRoute) {
    resetErrors();
    downloadGpx.mutate(route.id);
  }

  function handleDelete(route: SavedRoute) {
    if (!window.confirm(`Usunąć trasę „${route.name}”?`)) return;
    resetErrors();
    deleteRoute.mutate(route.id);
  }

  const visible = useMemo(
    () =>
      (data ?? [])
        .map((r) => ({ ...r, vehicle: profiles.find(r.subprofile)?.vehicle }))
        .filter((r) => filter === "all" || r.vehicle === filter)
        .toSorted(SORTS[sort].compare),
    [data, filter, sort, profiles],
  );

  return (
    <PageLayout title="Zapisane trasy">
      <div className="flex flex-wrap items-center gap-3">
        <div className={`${segmented} min-w-0 flex-1`}>
          {FILTERS.map((f) => (
            <button
              key={f.value}
              type="button"
              className={segment}
              aria-pressed={filter === f.value}
              onClick={() => setFilter(f.value)}
            >
              {f.label}
            </button>
          ))}
        </div>
        <label className="flex items-center gap-2 text-sm">
          <span className="text-muted">Sortuj:</span>
          <select
            value={sort}
            onChange={(e) => setSort(e.target.value as Sort)}
            className="cursor-pointer rounded-lg border border-line bg-white px-2 py-2"
          >
            {(Object.keys(SORTS) as Sort[]).map((s) => (
              <option key={s} value={s}>
                {SORTS[s].label}
              </option>
            ))}
          </select>
        </label>
      </div>

      {isPending && <p className="mt-5 text-muted">Wczytywanie…</p>}
      {error && (
        <p role="alert" className="mt-5 text-sm text-red-600">
          {error.message}
        </p>
      )}
      {actionError && (
        <p role="alert" className="mt-5 text-sm text-red-600">
          {actionError.message}
        </p>
      )}
      {data && visible.length === 0 && (
        <p className="mt-5 text-muted">
          {data.length === 0 ? "Brak zapisanych tras." : "Brak tras tego typu."}
        </p>
      )}

      <ul className="mt-5 flex flex-col gap-3">
        {visible.map((r) => (
          <li key={r.id} className="rounded-xl border border-line p-4">
            <div className="flex items-start gap-3">
              <span className="grid size-10 shrink-0 place-items-center rounded-full bg-primary-soft text-primary">
                <FontAwesomeIcon
                  icon={r.vehicle ? VEHICLE_INFO[r.vehicle].icon : faRoute}
                />
              </span>
              <div className="min-w-0 flex-1">
                <h2 className="truncate font-semibold">{r.name}</h2>
                <p className="text-sm text-muted">
                  {r.vehicle && `${VEHICLE_INFO[r.vehicle].label} | `}
                  {profiles.find(r.subprofile)?.name ?? r.subprofile} |{" "}
                  {r.distanceKm.toLocaleString("pl-PL", {
                    maximumFractionDigits: 1,
                  })}{" "}
                  km | {new Date(r.createdAt).toLocaleDateString("pl-PL")}
                </p>
              </div>
            </div>
            <div className="mt-3 flex flex-wrap gap-2">
              <ActionButton
                icon={faMap}
                label="Pokaż na mapie"
                onClick={() => handleShow(r)}
                disabled={busy}
              />
              <ActionButton
                icon={faPen}
                label="Zmień nazwę"
                onClick={() => handleRename(r)}
                disabled={busy}
              />
              <ActionButton
                icon={faDownload}
                label="GPX"
                onClick={() => handleGpx(r)}
                disabled={busy}
              />
              <ActionButton
                icon={faTrash}
                label="Usuń"
                onClick={() => handleDelete(r)}
                disabled={busy}
              />
            </div>
          </li>
        ))}
      </ul>
    </PageLayout>
  );
}

export default SavedRoutesPage;
