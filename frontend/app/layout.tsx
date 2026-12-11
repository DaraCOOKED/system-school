import type { Metadata } from "next";
import type { ReactNode } from "react";
import localFont from "next/font/local";
import { strings } from "@/lib/strings";
import "./globals.css";

const inter = localFont({ src: "./fonts/inter.ttf", variable: "--font-inter", display: "swap" });
const khmer = localFont({ src: "./fonts/noto-sans-khmer.ttf", variable: "--font-khmer", display: "swap" });

export const metadata: Metadata = {
  title: `${strings.homeTitle} | ${strings.school}`,
  description: strings.homeDescription,
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return <html lang="en" className={`${inter.variable} ${khmer.variable}`}><body>{children}</body></html>;
}
