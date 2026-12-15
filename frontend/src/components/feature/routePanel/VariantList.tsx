import { faCheck, faFloppyDisk } from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { useState } from "react";
import { Link } from "react-router";
import useSaveRoute from "../../../hooks/useSaveRoute";
import { useAuthStore } from "../../../stores/authStore";
import { useRouteStore, type RouteOrigin } from "../../../stores/routeStore";
import type { RouteCollection } from "../../../types/route";
import { findSubprofile, PROFILES, vehicleOf } from "./routeProfiles";

type RouteFeature = RouteCollection["features"][number];

const DEFAULT_COLOR = "#1a73e8";

function formatKm(km: number): string {
  return km.toLocaleString("pl-PL", { maximumFractionDigits: 1 });
}

function defaultName(origin: RouteOrigin, km: number): string {
  const vehicle = PROFILES[vehicleOf(origin.subprofile)].label;
  const subprofile = findSubprofile(origin.subprofile).label;
  return `${vehicle} · ${subprofile} · ${Math.round(km)} km`;
}

function VariantList() {
  const routes = useRouteStore((s) => s.routes);
  const origin = useRouteStore((s) => s.origin);
  const selectedVariant = useRouteStore((s) => s.selectedVariant);
  const selectVariant = useRouteStore((s) => s.selectVariant);
  const user = useAuthStore((s) => s.user);
  const saveRoute = useSaveRoute();
  const [saved, setSaved] = useState<{
    routes: RouteCollection | null;
    indexes: number[];
  }>({ routes: null, indexes: [] });

  if (!routes || routes.features.length === 0) return null;

  const isSaved = (index: number) =>
    saved.routes === routes && saved.indexes.includes(index);

  function handleSave(feature: RouteFeature, index: number) {
    if (!origin || !routes) return;
    const km = feature.properties.lengthKm ?? origin.distanceKm;
    const name = window
      .prompt("Nazwa trasy", defaultName(origin, km))
      ?.trim();
    if (!name) return;

    const [startLon, startLat] = origin.start;
    saveRoute.mutate(
      {
        name,
        subprofile: origin.subprofile,
        distanceKm: km,
        startLat,
        startLon,
        seed: feature.properties.seed ?? null,
        geometry: feature.geometry,
      },
      {
        onSuccess: () =>
          setSaved((s) => ({
            routes,
            indexes: s.routes === routes ? [...s.indexes, index] : [index],
          })),
      },
    );
  }

  return (
    <section className="mt-5 border-t border-line pt-4">
      <h2 className="mb-2 text-sm font-semibold">Warianty</h2>
      <ul className="flex flex-col gap-1.5">
        {routes.features.map((feature, index) => {
          const { lengthKm, deviationPct, stroke, variant } =
            feature.properties;
          return (
            <li key={index} className="flex items-center gap-2">
              <button
                type="button"
                aria-pressed={selectedVariant === index}
                onClick={() =>
                  selectVariant(selectedVariant === index ? null : index)
                }
                className="flex min-w-0 flex-1 cursor-pointer items-center gap-2.5 rounded-lg border border-line px-3 py-2 text-left hover:border-primary aria-pressed:border-primary aria-pressed:bg-primary-soft"
              >
                <span
                  aria-hidden
                  className="size-3 shrink-0 rounded-full"
                  style={{ backgroundColor: stroke ?? DEFAULT_COLOR }}
                />
                <span className="font-semibold">
                  {lengthKm !== undefined
                    ? `${formatKm(lengthKm)} km`
                    : `Wariant ${variant ?? index + 1}`}
                </span>
                {deviationPct !== undefined && (
                  <span className="text-sm text-muted">
                    odchyłka {formatKm(deviationPct)}%
                  </span>
                )}
              </button>
              {user && origin && (
                <button
                  type="button"
                  onClick={() => handleSave(feature, index)}
                  disabled={saveRoute.isPending || isSaved(index)}
                  className="flex shrink-0 cursor-pointer items-center gap-1.5 rounded-full border border-line px-3 py-2 text-sm hover:border-primary hover:text-primary disabled:cursor-default disabled:opacity-60 disabled:hover:border-line disabled:hover:text-inherit"
                >
                  <FontAwesomeIcon
                    icon={isSaved(index) ? faCheck : faFloppyDisk}
                  />
                  {isSaved(index) ? "Zapisano" : "Zapisz"}
                </button>
              )}
            </li>
          );
        })}
      </ul>

      {!user && origin && (
        <p className="mt-3 text-sm">
          <Link
            to="/logowanie"
            state={{ from: "/" }}
            className="font-semibold text-primary hover:underline"
          >
            Zaloguj się, aby zapisać
          </Link>
        </p>
      )}
      {saveRoute.error && (
        <p role="alert" className="mt-3 text-sm text-red-600">
          {saveRoute.error.message}
        </p>
      )}
    </section>
  );
}

export default VariantList;
