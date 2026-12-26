"use client";

import Link from "next/link";
import { useId, useRef, useState, useSyncExternalStore, type MouseEvent } from "react";
import { Archive, Boxes, CalendarDays, ChartColumn, ChevronDown, ClipboardList, Copy, History, LayoutDashboard, Package, type LucideIcon } from "lucide-react";
import type { ServiceCode } from "@/features/services/api";

type NavItem = {
  label: string;
  icon: LucideIcon;
  path: string;
  fragment?: string;
  compactLabel?: string;
  matchDetails?: boolean;
  title?: string;
};

type ServiceMenu = {
  id: "materials" | ServiceCode;
  label: string;
  icon: LucideIcon;
  compactLabel?: string;
  links: NavItem[];
};

function serviceMenu(
  id: ServiceCode,
  label: string,
  icon: LucideIcon,
  requestsLabel: string,
  extraLinks: Pick<NavItem, "label" | "icon" | "path">[],
): ServiceMenu {
  const path = `/admin/services/${id}`;
  return {
    id,
    label,
    icon,
    links: [
      { path, label: "Overview", icon: LayoutDashboard },
      { path: `${path}/requests`, label: requestsLabel, icon: ClipboardList, matchDetails: true },
      ...extraLinks,
      { path: `${path}/reports`, label: "Reports & Analytics", icon: ChartColumn },
    ],
  };
}

const serviceMenus: ServiceMenu[] = [
  {
    id: "materials",
    label: "Material Overview",
    compactLabel: "Materials",
    icon: Package,
    links: [
      { path: "/admin/material-overview", label: "Overview", icon: LayoutDashboard },
      { path: "/admin/requests", label: "Material Requests", compactLabel: "Requests", icon: ClipboardList, matchDetails: true },
      { path: "/admin/inventory", label: "Inventory Management", compactLabel: "Inventory", icon: Boxes },
      { path: "/admin/stock-history", label: "Stock History", icon: History },
      { path: "/admin/reports", label: "Reports & Analytics", icon: ChartColumn },
    ],
  },
  serviceMenu("event-support", "Event Support", CalendarDays, "Event Requests", [
    { path: "/admin/services/event-support/calendar", label: "Event Calendar", icon: CalendarDays },
  ]),
  serviceMenu("archived-files", "Archived File Request", Archive, "File Requests", [
    { path: "/admin/services/archived-files/files", label: "File Management", icon: Archive },
    { path: "/admin/services/archived-files/history", label: "File History", icon: History },
  ]),
  serviceMenu("copying", "Copying Request", Copy, "Copying Requests", [
    { path: "/admin/services/copying/history", label: "Copying History", icon: History },
  ]),
];

function matchesPath(item: NavItem, path: string) {
  return item.path === path || Boolean(item.matchDetails && (path.startsWith(`${item.path}/`)
    || item.path.endsWith("/requests") && path.startsWith(item.path.slice(0, -"requests".length))
      && /^\d+$/.test(path.slice(item.path.length - "requests".length))));
}

function subscribeToFragment(onChange: () => void) {
  window.addEventListener("hashchange", onChange);
  return () => window.removeEventListener("hashchange", onChange);
}

export function adminNavClass(active: boolean, iconOnly: boolean, compact: boolean) {
  return `flex w-full items-center rounded-lg font-semibold transition-colors ${
    compact ? "min-h-9 gap-2 px-2 text-[13px]" : "min-h-11 gap-3 px-3 text-sm"
  } ${iconOnly ? "justify-center px-2" : ""} ${
    active ? "border-l-4 border-[#f58220] bg-white text-brand-900" : "text-white/85 hover:bg-white/10"
  }`;
}

export function AdminNavigation({
  path, compact, iconOnly, onNavigate,
}: {
  path: string;
  compact: boolean;
  iconOnly: boolean;
  onNavigate: () => void;
}) {
  const fragment = useSyncExternalStore(subscribeToFragment, () => window.location.hash, () => "");
  const id = useId();
  const navigationRef = useRef<HTMLElement>(null);
  const activeMenu = serviceMenus.find(({ links }) => links.some((item) => matchesPath(item, path)));
  const activeLink = activeMenu?.links.find((item) => item.path === path && item.fragment === fragment)
    ?? activeMenu?.links.find((item) => matchesPath(item, path));

  const location = path + fragment;
  const [selection, setSelection] = useState<{ location: string; menu: ServiceMenu["id"] | null }>();
  if (selection && selection.location !== location) setSelection(undefined);
  const openMenu = selection?.location === location ? selection.menu : activeMenu?.id ?? (iconOnly ? null : "materials");

  function followAnchor(event: MouseEvent<HTMLAnchorElement>) {
    if (!event.metaKey && !event.ctrlKey && !event.shiftKey && !event.altKey) onNavigate();
  }

  return (
    <nav
      ref={navigationRef}
      aria-label="Admin"
      className={`relative mt-3 min-h-0 flex-1 space-y-1 ${iconOnly ? "" : "overflow-y-auto"}`}
      onKeyDown={(event) => {
        if (event.key !== "Escape" || !openMenu) return;
        event.stopPropagation();
        navigationRef.current?.querySelector<HTMLButtonElement>(`[aria-controls="${id}-${openMenu}"]`)?.focus();
        setSelection({ location, menu: null });
      }}
    >
      <Link href="/admin" onNavigate={onNavigate} title={compact || iconOnly ? "Dashboard" : undefined} aria-label={iconOnly ? "Dashboard" : undefined} aria-current={path === "/admin" ? "page" : undefined} className={adminNavClass(path === "/admin", iconOnly, compact)}>
        <LayoutDashboard size={compact ? 16 : 18} />
        {!iconOnly && "Dashboard"}
      </Link>
      {serviceMenus.map(({ id: menu, label, compactLabel, icon: Icon, links }) => {
        const open = openMenu === menu;
        const panelId = `${id}-${menu}`;
        return (
          <div key={menu} className="relative">
            <button
              type="button"
              aria-controls={panelId}
              aria-expanded={open}
              aria-label={label}
              title={compact || iconOnly ? label : undefined}
              onClick={() => setSelection({ location, menu: open ? null : menu })}
              className={adminNavClass(activeMenu?.id === menu, iconOnly, compact)}
            >
              <Icon size={compact ? 16 : 18} className="shrink-0" />
              {!iconOnly && <>
                <span className="truncate whitespace-nowrap">{compact && compactLabel ? compactLabel : label}</span>
                <ChevronDown size={16} className={`ml-auto shrink-0 transition-transform motion-reduce:transition-none ${open ? "rotate-180" : ""}`} />
              </>}
            </button>
            <div
              id={panelId}
              inert={!open}
              className={iconOnly
                ? `absolute left-full top-0 z-50 ml-3 w-64 rounded-xl border border-white/15 bg-[#024a6c] p-2 shadow-xl transition duration-200 motion-reduce:transition-none ${open ? "opacity-100" : "pointer-events-none -translate-x-1 opacity-0"}`
                : `grid transition-[grid-template-rows,opacity] duration-200 ease-in-out motion-reduce:transition-none ${open ? "grid-rows-[1fr] opacity-100" : "grid-rows-[0fr] opacity-0"}`}
            >
              <div className={iconOnly ? "space-y-1" : "min-h-0 overflow-hidden"}>
                <div className={iconOnly ? "space-y-1" : "mt-1 ml-5 space-y-1 border-l border-white/25 pl-3"}>
                  {links.map((item) => {
                    const { path: linkPath, fragment: target, label, icon: ChildIcon, compactLabel, title } = item;
                    const active = item === activeLink;
                    const current = target && fragment === target ? "location" : "page";
                    const props = {
                      "aria-current": active ? current : undefined,
                      title: title ?? (compact ? label : undefined),
                      className: adminNavClass(active, false, compact),
                    } as const;
                    const content = <>
                      <ChildIcon size={compact ? 15 : 16} className="shrink-0" />
                      <span className="min-w-0 whitespace-normal leading-tight">{compact && compactLabel ? compactLabel : label}</span>
                    </>;
                    const href = linkPath + (target ?? "");
                    return target && linkPath === path
                      ? <a key={href} href={target} onClick={followAnchor} {...props}>{content}</a>
                      : <Link key={href} href={href} onNavigate={onNavigate} {...props}>{content}</Link>;
                  })}
                </div>
              </div>
            </div>
          </div>
        );
      })}
    </nav>
  );
}
