import {
  faDownload,
  faMap,
  faPen,
  faTrash,
  type IconDefinition,
} from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { useMemo, useState } from "react";
import {
  findSubprofile,
  PROFILES,
  VEHICLES,
} from "../components/feature/routePanel/routeProfiles";
import PageLayout from "../components/layout/PageLayout/PageLayout";
import useSavedRoutes from "../hooks/useSavedRoutes";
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
  ...VEHICLES.map((v) => ({ value: v, label: PROFILES[v].label })),
];

const segmented = "flex overflow-hidden rounded-lg border border-line";
const segment =
  "flex-1 cursor-pointer bg-white px-3 py-2 not-first:border-l not-first:border-line aria-pressed:bg-primary-soft aria-pressed:font-semibold aria-pressed:text-primary";

const ACTIONS: { label: string; icon: IconDefinition }[] = [
  { label: "Pokaż na mapie", icon: faMap },
  { label: "Zmień nazwę", icon: faPen },
  { label: "GPX", icon: faDownload },
  { label: "Usuń", icon: faTrash },
];

function SavedRoutesPage() {
  const [filter, setFilter] = useState<Filter>("all");
  const [sort, setSort] = useState<Sort>("newest");
  const { data, isPending, error } = useSavedRoutes();

  const visible = useMemo(
    () =>
      (data ?? [])
        .filter((r) => filter === "all" || r.vehicle === filter)
        .toSorted(SORTS[sort].compare),
    [data, filter, sort],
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
                <FontAwesomeIcon icon={PROFILES[r.vehicle].icon} />
              </span>
              <div className="min-w-0 flex-1">
                <h2 className="truncate font-semibold">{r.name}</h2>
                <p className="text-sm text-muted">
                  {PROFILES[r.vehicle].label} ·{" "}
                  {findSubprofile(r.subprofile).label} ·{" "}
                  {r.distanceKm.toLocaleString("pl-PL", {
                    maximumFractionDigits: 1,
                  })}{" "}
                  km · {new Date(r.createdAt).toLocaleDateString("pl-PL")}
                </p>
              </div>
            </div>
            <div className="mt-3 flex flex-wrap gap-2">
              {ACTIONS.map((a) => (
                <button
                  key={a.label}
                  type="button"
                  disabled
                  title="Wkrótce"
                  className="flex items-center gap-1.5 rounded-full border border-line px-3 py-1 text-sm disabled:cursor-not-allowed disabled:opacity-50"
                >
                  <FontAwesomeIcon icon={a.icon} />
                  {a.label}
                </button>
              ))}
            </div>
          </li>
        ))}
      </ul>
    </PageLayout>
  );
}

export default SavedRoutesPage;
