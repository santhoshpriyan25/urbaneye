import { useEffect } from 'react';
import { CircleMarker, MapContainer, Marker, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet';
import L from 'leaflet';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import { Link } from 'react-router-dom';
import type { MapPoint } from '../types';
import { PRIORITY_COLORS, label } from './Badges';

// Fix default marker icons under Vite bundling
L.Icon.Default.mergeOptions({ iconUrl: markerIcon, iconRetinaUrl: markerIcon2x, shadowUrl: markerShadow });

export const DEFAULT_CENTER: [number, number] = [9.9252, 78.1198]; // Madurai; change to your city
const TILE = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
const ATTR = '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors';

function ClickHandler({ onPick }: { onPick: (lat: number, lng: number) => void }) {
  useMapEvents({ click: (e) => onPick(e.latlng.lat, e.latlng.lng) });
  return null;
}

function Recenter({ center }: { center: [number, number] }) {
  const map = useMap();
  useEffect(() => { map.setView(center, Math.max(map.getZoom(), 15)); }, [center, map]);
  return null;
}

export function LocationPicker({ value, onChange }: { value: [number, number] | null; onChange: (lat: number, lng: number) => void }) {
  return (
    <MapContainer center={value ?? DEFAULT_CENTER} zoom={13} scrollWheelZoom>
      <TileLayer url={TILE} attribution={ATTR} />
      <ClickHandler onPick={onChange} />
      {value && (
        <>
          <Recenter center={value} />
          <Marker position={value} draggable eventHandlers={{ dragend: (e) => { const p = (e.target as L.Marker).getLatLng(); onChange(p.lat, p.lng); } }} />
        </>
      )}
    </MapContainer>
  );
}

export function SingleLocation({ lat, lng }: { lat: number; lng: number }) {
  return (
    <MapContainer center={[lat, lng]} zoom={16} scrollWheelZoom={false}>
      <TileLayer url={TILE} attribution={ATTR} />
      <Marker position={[lat, lng]} />
    </MapContainer>
  );
}

export function IssuesMap({ points, linkPrefix = '/admin/complaints/' }: { points: MapPoint[]; linkPrefix?: string }) {
  const center: [number, number] = points.length ? [points[0].latitude, points[0].longitude] : DEFAULT_CENTER;
  return (
    <MapContainer center={center} zoom={12} scrollWheelZoom>
      <TileLayer url={TILE} attribution={ATTR} />
      {points.map((p) => (
        <CircleMarker key={p.id} center={[p.latitude, p.longitude]} radius={p.status === 'RESOLVED' ? 6 : 9}
          pathOptions={{ color: p.overdue ? '#111827' : p.status === 'RESOLVED' ? '#0d9488' : PRIORITY_COLORS[p.priority], fillColor: p.status === 'RESOLVED' ? '#0d9488' : PRIORITY_COLORS[p.priority], fillOpacity: p.status === 'RESOLVED' ? 0.35 : 0.75, weight: p.overdue ? 4 : 2 }}>
          <Popup>
            <div className="space-y-1 text-sm">
              <div className="font-semibold">{p.complaintCode}</div>
              <div>{p.title}</div>
              <div className="text-xs text-slate-500">{p.categoryName} · {label(p.status)} · {label(p.priority)}{p.overdue ? ' · OVERDUE' : ''}</div>
              <Link to={`${linkPrefix}${p.id}`} className="text-brand-600 underline">Open</Link>
            </div>
          </Popup>
        </CircleMarker>
      ))}
    </MapContainer>
  );
}

/** Read-only public map: no links into private pages. */
export function PublicMap({ points }: { points: { complaintCode: string; title: string; latitude: number; longitude: number; status: string; priority: string; categoryName: string; overdue: boolean; supportCount: number }[] }) {
  const center: [number, number] = points.length ? [points[0].latitude, points[0].longitude] : DEFAULT_CENTER;
  return (
    <MapContainer center={center} zoom={12} scrollWheelZoom>
      <TileLayer url={TILE} attribution={ATTR} />
      {points.map((p) => (
        <CircleMarker key={p.complaintCode} center={[p.latitude, p.longitude]} radius={p.status === 'RESOLVED' ? 6 : 9}
          pathOptions={{ color: p.overdue ? '#111827' : p.status === 'RESOLVED' ? '#0d9488' : PRIORITY_COLORS[p.priority], fillColor: p.status === 'RESOLVED' ? '#0d9488' : PRIORITY_COLORS[p.priority], fillOpacity: p.status === 'RESOLVED' ? 0.35 : 0.75, weight: p.overdue ? 4 : 2 }}>
          <Popup>
            <div className="space-y-1 text-sm">
              <div className="font-semibold">{p.complaintCode}</div>
              <div>{p.title}</div>
              <div className="text-xs text-slate-500">{p.categoryName} · {label(p.status)}{p.overdue ? ' · OVERDUE' : ''}</div>
              {p.supportCount > 0 && <div className="text-xs text-slate-500">{p.supportCount} citizen(s) also affected</div>}
            </div>
          </Popup>
        </CircleMarker>
      ))}
    </MapContainer>
  );
}
