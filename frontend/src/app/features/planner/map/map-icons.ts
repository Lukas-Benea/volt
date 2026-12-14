import * as L from 'leaflet';

/** Map markers as small HTML plates, styled in route-map.scss with design tokens. */
export function startIcon(): L.DivIcon {
  return L.divIcon({ className: 'mk mk-start', iconSize: [18, 18], html: '' });
}

export function endIcon(): L.DivIcon {
  return L.divIcon({ className: 'mk mk-end', iconSize: [18, 18], html: '' });
}

export function viaIcon(): L.DivIcon {
  return L.divIcon({ className: 'mk mk-via', iconSize: [14, 14], html: '' });
}

export function stopIcon(position: number, selected: boolean): L.DivIcon {
  const size = selected ? 34 : 28;
  return L.divIcon({
    className: 'mk mk-stop' + (selected ? ' is-selected' : ''),
    iconSize: [size, size],
    html: `<span>${position}</span>`,
  });
}

export function poiIcon(): L.DivIcon {
  return L.divIcon({ className: 'mk mk-poi', iconSize: [12, 12], html: '' });
}
