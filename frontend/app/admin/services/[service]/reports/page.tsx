"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { EmptyState, PageHeading } from "@/components/common/ui";
import { isServiceCode } from "@/features/services/api";
import { http } from "@/lib/http";

type Series = { label: string; total: number }[];
type Metrics = { monthly: Series; types?: Series; transport?: Series; letters?: Series; filings?: Series; years?: Series; departments?: Series; roles?: Series; documents?: Series; movements?: Series; paperMonthly?: Series; outstanding?: number; participants?: number; quantities?: { originals: number; single_sided: number; double_sided: number } };

function Chart({ title, rows }: { title: string; rows?: Series }) {
  return <section className="panel panel-pad"><h2 className="text-lg font-bold text-brand-900">{title}</h2>{rows?.length ? <div className="mt-5 h-64" role="img" aria-label={`${title}: ${rows.map((row) => `${row.label} ${row.total}`).join(", ")}`}><ResponsiveContainer width="100%" height="100%"><BarChart data={rows}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="label" tick={{ fontSize: 11 }} /><YAxis allowDecimals={false} /><Tooltip /><Bar dataKey="total" fill="#006fba" /></BarChart></ResponsiveContainer></div> : <EmptyState>No recorded activity.</EmptyState>}</section>;
}

export default function ServiceReportsPage() {
  const { service } = useParams<{ service: string }>();
  const [data, setData] = useState<Metrics | null>(null);
  const [error, setError] = useState("");
  useEffect(() => { if (isServiceCode(service)) http<Metrics>(`/admin/services/${service}/analytics`).then(setData).catch(() => setError("Reports could not be loaded.")); }, [service]);
  if (!isServiceCode(service)) return <PageHeading title="Service not found" />;
  async function download() {
    try {
      const response = await fetch(`/api/admin/services/${service}/export.xlsx`, { credentials: "same-origin" });
      if (!response.ok) throw new Error();
      const url = URL.createObjectURL(await response.blob());
      const link = document.createElement("a"); link.href = url; link.download = `${service}-requests.xlsx`; link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch { setError("Excel export could not be downloaded."); }
  }
  const quantities = data?.quantities;
  return <main><PageHeading title="Reports & Analytics" description="Calculated from saved requests and document movements." action={<button className="btn btn-secondary" onClick={download}>Export Excel</button>} />
    {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
    {service === "event-support" && <div className="mb-5 grid gap-4 sm:grid-cols-2"><div className="panel panel-pad"><p className="text-sm text-muted">Total event participants</p><strong className="text-3xl">{data?.participants ?? "—"}</strong></div><div className="panel panel-pad"><p className="text-sm text-muted">Transportation requests</p><strong className="text-3xl">{data?.transport?.find((row) => row.label === "Yes")?.total ?? 0}</strong></div></div>}
    {service === "copying" && <div className="mb-5 grid gap-4 sm:grid-cols-3">{[["Original papers", quantities?.originals], ["Single-sided", quantities?.single_sided], ["Double-sided", quantities?.double_sided]].map(([label, value]) => <div className="panel panel-pad" key={label}><p className="text-sm text-muted">{label}</p><strong className="text-3xl">{value ?? "—"}</strong></div>)}</div>}
    {service === "archived-files" && <div className="panel panel-pad mb-5"><p className="text-sm text-muted">Outstanding retrieved files</p><strong className="text-3xl">{data?.outstanding ?? "—"}</strong></div>}
    <div className="grid gap-5 lg:grid-cols-2"><Chart title="Monthly request activity" rows={data?.monthly} />
      {service === "event-support" && <><Chart title="Event types" rows={data?.types} /><Chart title="Transportation demand" rows={data?.transport} /><Chart title="Document support demand" rows={data?.letters} /></>}
      {service === "archived-files" && <><Chart title="Request types" rows={data?.types} /><Chart title="Filing types" rows={data?.filings} /><Chart title="Academic years" rows={data?.years} /><Chart title="Monthly document movements" rows={data?.movements} /><Chart title="Current document states" rows={data?.documents} /></>}
      {service === "copying" && <><Chart title="Monthly copied sheets" rows={data?.paperMonthly} /><Chart title="Volume by department" rows={data?.departments} /><Chart title="Volume by requester role" rows={data?.roles} /><Chart title="Single-sided versus double-sided" rows={quantities ? [{ label: "Single-sided", total: quantities.single_sided }, { label: "Double-sided", total: quantities.double_sided }] : undefined} /></>}
    </div>
  </main>;
}
