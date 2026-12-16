import {
  faCheck,
  faFloppyDisk,
  faRotateRight,
} from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { Link } from "react-router";
import useGenerateRoutes from "../../../hooks/useGenerateRoutes";
import useProfiles from "../../../hooks/useProfiles";
import useSaveRoute from "../../../hooks/useSaveRoute";
import { useAuthStore } from "../../../stores/authStore";
import { useRouteStore, type RouteOrigin } from "../../../stores/routeStore";
import type { RouteCollection, Subprofile } from "../../../types/route";
import { VEHICLE_INFO } from "./routeProfiles";

type RouteFeature = RouteCollection["features"][number];

const DEFAULT_COLOR = "#1a73e8";

function formatKm(km: number): string {
  return km.toLocaleString("pl-PL", { maximumFractionDigits: 1 });
}

function plural(n: number, one: string, few: string, many: string): string {
  if (n === 1) return one;
  const lastTwo = n % 100;
  const last = n % 10;
  if (last >= 2 && last <= 4 && (lastTwo < 12 || lastTwo > 14)) return few;
  return many;
}

function formatDuration(minutes: number): string {
  if (minutes < 60) return `${minutes} min`;
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return m === 0 ? `${h} h` : `${h} h ${m} min`;
}

function metrics(properties: RouteFeature["properties"]): string[] {
  const { durationMin, turns, turnsPerKm, pavedPct, unpavedPct } = properties;
  const parts: string[] = [];
  if (durationMin !== undefined) parts.push(formatDuration(durationMin));
  if (turns !== undefined) {
    const label = plural(turns, "zakręt", "zakręty", "zakrętów");
    parts.push(
      turnsPerKm !== undefined
        ? `${turns} ${label} (${formatKm(turnsPerKm)}/km)`
        : `${turns} ${label}`,
    );
  }
  if (pavedPct !== undefined && unpavedPct !== undefined) {
    parts.push(
      `utwardzona ${Math.round(pavedPct)}%, nieutwardzona ${Math.round(unpavedPct)}%`,
    );
  }
  return parts;
}

function defaultName(
  origin: RouteOrigin,
  profile: Subprofile | undefined,
  km: number,
): string {
  const prefix = profile
    ? `${VEHICLE_INFO[profile.vehicle].label}_${profile.name}`
    : origin.subprofile;
  return `${prefix}_${Math.round(km)}km`;
}

function VariantList() {
  const routes = useRouteStore((s) => s.routes);
  const origin = useRouteStore((s) => s.origin);
  const selectedVariant = useRouteStore((s) => s.selectedVariant);
  const selectVariant = useRouteStore((s) => s.selectVariant);
  const savedVariants = useRouteStore((s) => s.savedVariants);
  const markVariantSaved = useRouteStore((s) => s.markVariantSaved);
  const user = useAuthStore((s) => s.user);
  const saveRoute = useSaveRoute();
  const { regenerate, isPending, error } = useGenerateRoutes();
  const profiles = useProfiles();

  if (!routes || routes.features.length === 0) return null;

  const isSaved = (index: number) => savedVariants.includes(index);

  function handleSave(feature: RouteFeature, index: number) {
    if (!origin || !routes) return;
    const km = feature.properties.lengthKm ?? origin.distanceKm;
    const name = window
      .prompt(
        "Nazwa trasy",
        defaultName(origin, profiles.find(origin.subprofile), km),
      )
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
        onSuccess: () => markVariantSaved(routes, index),
      },
    );
  }

  return (
    <section className="mt-5 border-t border-line pt-4">
      <div className="mb-2 flex items-center justify-between gap-2">
        <h2 className="text-sm font-semibold">Warianty</h2>
        {origin && (
          <button
            type="button"
            onClick={() => regenerate(origin)}
            disabled={isPending}
            className="flex cursor-pointer items-center gap-1.5 rounded-full border border-line px-3 py-1.5 text-sm hover:border-primary hover:text-primary disabled:cursor-wait disabled:opacity-60"
          >
            <FontAwesomeIcon icon={faRotateRight} spin={isPending} />
            Inna trasa
          </button>
        )}
      </div>
      {routes.warnings?.map((warning) => (
        <p
          key={warning}
          role="status"
          className="mb-2 rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900"
        >
          {warning}
        </p>
      ))}
      <ul className="flex flex-col gap-1.5">
        {routes.features.map((feature, index) => {
          const { lengthKm, deviationPct, stroke, variant } =
            feature.properties;
          const details = metrics(feature.properties);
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
                <span className="flex min-w-0 flex-col">
                  <span className="flex flex-wrap items-baseline gap-x-2">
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
                  </span>
                  {details.map((d) => (
                    <span key={d} className="text-xs text-muted">
                      {d}
                    </span>
                  ))}
                </span>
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
      {error && (
        <p role="alert" className="mt-3 text-sm text-red-600">
          {error.message}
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
