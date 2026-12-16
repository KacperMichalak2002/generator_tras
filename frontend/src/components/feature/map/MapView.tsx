import {
  GeolocateControl,
  LngLatBounds,
  MapLibreMap,
  Marker,
  NavigationControl,
  setWorkerUrl,
  type GeoJSONSource,
} from "maplibre-gl";
import workerUrl from "maplibre-gl/dist/maplibre-gl-worker.mjs?url";
import { useEffect, useRef, useState } from "react";
import { osmStyle } from "./osmStyle";
import { DEFAULT_CENTER, DEFAULT_ZOOM } from "../../../config/map";
import "maplibre-gl/dist/maplibre-gl.css";
import { useRouteStore } from "../../../stores/routeStore";
import type { RouteCollection } from "../../../types/route";
import { detailFeatures } from "../routePanel/routeDetails";

setWorkerUrl(workerUrl);

const ROUTES_SOURCE = "routes";
const DETAILS_SOURCE = "route-details";
const GEOLOCATE_WAITING = "maplibregl-ctrl-geolocate-waiting";
const EMPTY: RouteCollection = { type: "FeatureCollection", features: [] };

function boundsOf(routes: RouteCollection): LngLatBounds | null {
  const bounds = new LngLatBounds();
  for (const feature of routes.features) {
    for (const [lng, lat] of feature.geometry.coordinates) {
      bounds.extend([lng, lat]);
    }
  }
  return bounds.isEmpty() ? null : bounds;
}

const DIMMED_OPACITY = 0.3;

function highlight(
  routes: RouteCollection,
  selected: number | null,
): RouteCollection {
  if (selected === null || !routes.features[selected]) return routes;
  const dimmed = routes.features
    .filter((_, i) => i !== selected)
    .map((f) => ({
      ...f,
      properties: { ...f.properties, "line-opacity": DIMMED_OPACITY },
    }));
  return { ...routes, features: [...dimmed, routes.features[selected]] };
}

function MapView() {
  const routes = useRouteStore((s) => s.routes);
  const selectedVariant = useRouteStore((s) => s.selectedVariant);
  const detailMode = useRouteStore((s) => s.detailMode);
  const start = useRouteStore((s) => s.start);
  const containerRef = useRef<HTMLDivElement>(null);
  const markerRef = useRef<Marker | null>(null);
  const [map, setMap] = useState<MapLibreMap | null>(null);

  useEffect(() => {
    if (!containerRef.current) return;

    const instance = new MapLibreMap({
      container: containerRef.current,
      style: osmStyle,
      center: DEFAULT_CENTER,
      zoom: DEFAULT_ZOOM,
    });
    instance.addControl(new NavigationControl(), "bottom-right");

    const geolocate = new GeolocateControl({
      positionOptions: {
        enableHighAccuracy: false,
        maximumAge: 5 * 60 * 1000,
        timeout: 10_000,
      },
      trackUserLocation: false,
      showAccuracyCircle: true,
      fitBoundsOptions: { maxZoom: 14 },
    });
    instance.addControl(geolocate, "bottom-right");

    const geolocateButton = instance
      .getContainer()
      .querySelector<HTMLButtonElement>(".maplibregl-ctrl-geolocate");
    const setWaiting = (waiting: boolean) =>
      geolocateButton?.classList.toggle(GEOLOCATE_WAITING, waiting);

    geolocateButton?.addEventListener("click", () => setWaiting(true));
    geolocate.on("geolocate", (e) => {
      setWaiting(false);
      useRouteStore
        .getState()
        .setStart([e.coords.longitude, e.coords.latitude]);
    });
    geolocate.on("outofmaxbounds", () => setWaiting(false));
    geolocate.on("error", (e) => {
      setWaiting(false);
      console.warn("Nie udało się pobrać lokalizacji:", e.message);
    });

    instance.on("click", (e) =>
      useRouteStore.getState().setStart(e.lngLat.toArray()),
    );

    instance.on("load", () => {
      instance.addSource(ROUTES_SOURCE, { type: "geojson", data: EMPTY });
      instance.addLayer({
        id: "routes-line",
        type: "line",
        source: ROUTES_SOURCE,
        layout: { "line-join": "round", "line-cap": "round" },
        paint: {
          "line-color": ["coalesce", ["get", "stroke"], "#1a73e8"],
          "line-width": ["coalesce", ["get", "stroke-width"], 4],
          "line-opacity": ["coalesce", ["get", "line-opacity"], 0.85],
        },
      });
      instance.addSource(DETAILS_SOURCE, { type: "geojson", data: EMPTY });
      instance.addLayer({
        id: "route-details-casing",
        type: "line",
        source: DETAILS_SOURCE,
        layout: { "line-join": "round", "line-cap": "round" },
        paint: { "line-color": "#ffffff", "line-width": 9 },
      });
      instance.addLayer({
        id: "route-details-line",
        type: "line",
        source: DETAILS_SOURCE,
        layout: { "line-join": "round", "line-cap": "round" },
        paint: { "line-color": ["get", "color"], "line-width": 5 },
      });
      setMap(instance);
    });

    return () => instance.remove();
  }, []);

  useEffect(() => {
    if (!map) return;
    if (!start) {
      markerRef.current?.remove();
      markerRef.current = null;
      return;
    }
    if (!markerRef.current) {
      const marker = new Marker({ color: "#1a73e8", draggable: true });
      marker.on("dragend", () =>
        useRouteStore.getState().setStart(marker.getLngLat().toArray()),
      );
      markerRef.current = marker;
    }
    markerRef.current.setLngLat(start).addTo(map);
  }, [map, start]);

  useEffect(() => {
    if (!map) return;
    map
      .getSource<GeoJSONSource>(ROUTES_SOURCE)
      ?.setData(routes ? highlight(routes, selectedVariant) : EMPTY);
  }, [map, routes, selectedVariant]);

  useEffect(() => {
    if (!map) return;
    const selected =
      routes && selectedVariant !== null
        ? routes.features[selectedVariant]
        : undefined;
    map
      .getSource<GeoJSONSource>(DETAILS_SOURCE)
      ?.setData(selected ? detailFeatures(selected, detailMode) : EMPTY);
  }, [map, routes, selectedVariant, detailMode]);

  useEffect(() => {
    if (!map) return;
    const bounds = routes && boundsOf(routes);
    if (bounds) {
      const left = window.innerWidth >= 768 ? 420 : 40;
      map.fitBounds(bounds, {
        padding: { top: 60, bottom: 60, right: 60, left },
      });
    }
  }, [map, routes]);

  return <div ref={containerRef} className="min-h-0 flex-1" />;
}

export default MapView;
