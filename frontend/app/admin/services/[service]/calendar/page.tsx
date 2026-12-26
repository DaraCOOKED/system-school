"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { EmptyState, PageHeading } from "@/components/common/ui";
import { RequestPreview } from "@/components/admin/request-preview";
import { type ServiceRequestRow } from "@/features/services/api";
import { http } from "@/lib/http";

type EventRow = ServiceRequestRow & { answers: string };

export default function EventCalendarPage() {
  const { service } = useParams<{ service: string }>();
  const [month, setMonth] = useState(() => new Date().toISOString().slice(0, 7));
  const [events, setEvents] = useState<EventRow[]>([]);
  const [error, setError] = useState("");
  useEffect(() => {
    if (service !== "event-support") return;
    let active = true;
    const start = `${month}-01`;
    const end = new Date(Number(month.slice(0, 4)), Number(month.slice(5)), 0).toISOString().slice(0, 10);
    (async () => {
      const all: EventRow[] = [];
      for (let page = 0; page < 100; page++) {
        const rows = await http<EventRow[]>(`/admin/services/event-support?status=APPROVED&eventFrom=${start}&eventTo=${end}&size=100&page=${page}`);
        all.push(...rows);
        if (rows.length < 100) break;
      }
      if (active) setEvents(all);
    })().catch(() => { if (active) setError("Calendar could not be loaded."); });
    return () => { active = false; };
  }, [month, service]);
  if (service !== "event-support") return <PageHeading title="Calendar unavailable" />;
  const year = Number(month.slice(0, 4)); const index = Number(month.slice(5)) - 1;
  const first = (new Date(year, index, 1).getDay() + 6) % 7;
  const count = new Date(year, index + 1, 0).getDate();
  const days = Array.from({ length: first + count }, (_, i) => i < first ? 0 : i - first + 1);
  const byDate = (day: number) => `${month}-${String(day).padStart(2, "0")}`;
  const eventDate = (row: EventRow) => { try { return JSON.parse(row.answers).eventDate as string; } catch { return ""; } };
  function move(delta: number) { const date = new Date(year, index + delta, 1); setMonth(`${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`); }
  return <main><PageHeading title="Event Calendar" description="Approved events on their requested event dates." />
    <div className="mb-5 flex items-center gap-3"><button className="btn btn-secondary" onClick={() => move(-1)}>Previous month</button><strong className="min-w-36 text-center">{new Date(year, index, 1).toLocaleString("en", { month: "long", year: "numeric" })}</strong><button className="btn btn-secondary" onClick={() => move(1)}>Next month</button></div>
    {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    <div className="grid grid-cols-7 gap-1 text-center text-xs font-bold text-muted">{["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].map((name) => <span key={name}>{name}</span>)}</div>
    <div className="mt-2 grid grid-cols-7 gap-1">{days.map((day, cell) => <div key={cell} className="min-h-28 rounded-lg border border-line bg-white p-2">{day > 0 && <><strong className="text-sm">{day}</strong><div className="mt-2 space-y-1">{events.filter((row) => eventDate(row) === byDate(day)).map((row) => <RequestPreview key={row.id} kind="event-support" id={row.id} href={`/admin/services/event-support/${row.id}`} label={`${row.summary} · ${row.requester_name}`} readOnly className="block w-full rounded bg-brand-50 px-2 py-1 text-left text-xs font-semibold text-brand-900 hover:bg-brand-100 focus-visible:outline" />)}</div></>}</div>)}</div>
    {!events.length && !error && <EmptyState>No approved events in this month.</EmptyState>}
  </main>;
}
