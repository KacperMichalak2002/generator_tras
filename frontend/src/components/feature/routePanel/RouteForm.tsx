import { faRoute } from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import type { SubmitEvent } from "react";
import useGenerateRoutes from "../../../hooks/useGenerateRoutes";
import useProfiles from "../../../hooks/useProfiles";
import { useRouteStore } from "../../../stores/routeStore";
import type {
  RouteParams,
  SubprofileId,
  VehicleType,
} from "../../../types/route";
import { clamp, VEHICLE_INFO } from "./routeProfiles";

const group = "flex min-w-0 flex-col gap-1.5";
const label = "mb-1.5 text-sm font-semibold";
const segmented = "flex overflow-hidden rounded-lg border border-line";
const segment =
  "flex flex-1 cursor-pointer items-center justify-center gap-1.5 bg-white px-1 py-2 not-first:border-l not-first:border-line aria-pressed:bg-primary-soft aria-pressed:font-semibold aria-pressed:text-primary";

function RouteForm() {
  const params = useRouteStore((s) => s.params);
  const updateParams = useRouteStore((s) => s.updateParams);
  const start = useRouteStore((s) => s.start);
  const setStart = useRouteStore((s) => s.setStart);
  const { generate, isPending, error } = useGenerateRoutes();
  const profiles = useProfiles();
  const sub =
    profiles.find(params.subprofile) ??
    profiles.forVehicle(params.vehicle)[0] ??
    profiles.profiles[0];

  if (!sub) {
    return profiles.error ? (
      <p role="alert" className="text-sm text-red-600">
        {profiles.error.message}
      </p>
    ) : (
      <p className="text-muted">
        {profiles.isPending ? "Wczytywanie profili…" : "Brak profili tras."}
      </p>
    );
  }

  function update<K extends keyof RouteParams>(key: K, value: RouteParams[K]) {
    updateParams({ [key]: value });
  }

  function selectSubprofile(id: SubprofileId) {
    const s = profiles.find(id);
    if (!s) return;
    updateParams({
      vehicle: s.vehicle,
      subprofile: s.id,
      distanceKm: clamp(params.distanceKm, s.minKm, s.maxKm),
    });
  }

  function selectVehicle(vehicle: VehicleType) {
    const first = profiles.forVehicle(vehicle)[0];
    if (first) selectSubprofile(first.id);
  }

  function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!sub) return;
    generate({
      ...params,
      vehicle: sub.vehicle,
      subprofile: sub.id,
      distanceKm: clamp(params.distanceKm, sub.minKm, sub.maxKm),
    });
  }

  return (
    <form
      className="flex flex-col gap-4.5 accent-primary"
      onSubmit={handleSubmit}
    >
      <fieldset className={group}>
        <legend className={label}>Pojazd</legend>
        <div className={segmented}>
          {profiles.vehicles.map((v) => (
            <button
              key={v}
              type="button"
              className={segment}
              aria-pressed={sub.vehicle === v}
              onClick={() => selectVehicle(v)}
            >
              <FontAwesomeIcon icon={VEHICLE_INFO[v].icon} />
              {VEHICLE_INFO[v].label}
            </button>
          ))}
        </div>
      </fieldset>

      <fieldset className={group}>
        <legend className={label}>Rodzaj</legend>
        <div className={segmented}>
          {profiles.forVehicle(sub.vehicle).map((s) => (
            <button
              key={s.id}
              type="button"
              className={segment}
              aria-pressed={sub.id === s.id}
              onClick={() => selectSubprofile(s.id)}
            >
              {s.name}
            </button>
          ))}
        </div>
      </fieldset>

      <div className={group}>
        <label htmlFor="distance" className={label}>
          Dystans
        </label>
        <div className="flex items-center gap-2">
          <input
            id="distance"
            type="range"
            className="min-w-0 flex-1"
            min={sub.minKm}
            max={sub.maxKm}
            value={params.distanceKm}
            onChange={(e) => update("distanceKm", Number(e.target.value))}
          />
          <input
            type="number"
            aria-label="Dystans w km"
            className="w-18 rounded-md border border-line px-1.5 py-1"
            min={sub.minKm}
            max={sub.maxKm}
            value={params.distanceKm}
            onChange={(e) => update("distanceKm", Number(e.target.value))}
            onBlur={() =>
              update(
                "distanceKm",
                clamp(params.distanceKm, sub.minKm, sub.maxKm),
              )
            }
          />
          <span>km</span>
        </div>
        <small className="text-muted">
          Zakres {sub.minKm}-{sub.maxKm} km
        </small>
      </div>

      <div className={group}>
        <label htmlFor="curviness" className={label}>
          Zakręty
        </label>
        <input
          id="curviness"
          type="range"
          min={0}
          max={100}
          value={params.curviness}
          onChange={(e) => update("curviness", Number(e.target.value))}
        />
        <div className="flex justify-between text-muted">
          <small>mało</small>
          <small>dużo</small>
        </div>
      </div>

      <label className="flex items-center gap-2">
        <input
          type="checkbox"
          checked={params.avoidMainRoads}
          onChange={(e) => update("avoidMainRoads", e.target.checked)}
        />
        Unikaj dróg głównych
      </label>

      <div className={group}>
        <span className={label}>Start</span>
        {start ? (
          <div className="flex items-center justify-between gap-2">
            <span className="text-sm">
              {start[1].toFixed(5)}, {start[0].toFixed(5)}
            </span>
            <button
              type="button"
              onClick={() => setStart(null)}
              className="cursor-pointer text-sm text-primary hover:underline"
            >
              Wyczyść
            </button>
          </div>
        ) : (
          <small className="text-muted">
            Kliknij na mapie albo użyj przycisku lokalizacji. Bez tego trasa
            zacznie się w Kielcach.
          </small>
        )}
      </div>

      <button
        type="submit"
        disabled={isPending}
        className="flex cursor-pointer items-center justify-center gap-2 rounded-full bg-primary p-3 font-semibold text-white hover:bg-primary-hover disabled:cursor-wait disabled:opacity-60"
      >
        <FontAwesomeIcon icon={faRoute} />
        {isPending ? "Wczytywanie…" : "Generuj trasę"}
      </button>

      {error && (
        <p role="alert" className="text-sm text-red-600">
          {error.message}
        </p>
      )}
    </form>
  );
}

export default RouteForm;
