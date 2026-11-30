import type { SavedRoute } from "../types/savedRoute";

const DEMO_ROUTES: SavedRoute[] = [
  {
    id: "1",
    name: "Pętla wokół Kielc",
    vehicle: "bike",
    subprofile: "bike_road",
    distanceKm: 52.4,
    createdAt: "2026-11-28T16:20:00Z",
  },
  {
    id: "2",
    name: "Gravel przez Góry Świętokrzyskie",
    vehicle: "bike",
    subprofile: "gravel",
    distanceKm: 86.1,
    createdAt: "2026-11-21T09:05:00Z",
  },
  {
    id: "3",
    name: "Szybka MTB po Kadzielni",
    vehicle: "bike",
    subprofile: "mtb",
    distanceKm: 18.7,
    createdAt: "2026-10-30T14:45:00Z",
  },
  {
    id: "4",
    name: "Motocyklem do Sandomierza",
    vehicle: "motorcycle",
    subprofile: "moto_road",
    distanceKm: 243.6,
    createdAt: "2026-11-25T07:30:00Z",
  },
  {
    id: "5",
    name: "Enduro Przysucha",
    vehicle: "motorcycle",
    subprofile: "moto_offroad",
    distanceKm: 64.0,
    createdAt: "2026-09-14T11:10:00Z",
  },
];

export async function getSavedRoutes(): Promise<SavedRoute[]> {
  await new Promise((resolve) => setTimeout(resolve, 400));
  return DEMO_ROUTES;
}
