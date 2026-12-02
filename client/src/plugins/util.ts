export function isValidLatLng(lat: number | undefined, lng: number | undefined) {
  if (lat === undefined || lng === undefined) {
    return false
  }
  
  const isFinitePair = Number.isFinite(lat) && Number.isFinite(lng)
  if (!isFinitePair) {
    return false
  }

  const withinWorldBounds =
    lat >= -90 &&
    lat <= 90 &&
    lng >= -180 &&
    lng <= 180

  return withinWorldBounds
}
