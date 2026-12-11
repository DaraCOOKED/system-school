import { strings } from "@/lib/strings";

export default function Home() {
  return (
    <main className="mx-auto max-w-5xl px-6 py-16">
      <p className="text-slate-600">{strings.school}</p>
      <h1 className="mt-2 text-3xl font-semibold text-slate-900">
        {strings.appName}
      </h1>
      <p className="mt-4 text-slate-600">{strings.foundation}</p>
    </main>
  );
}
