import Image from "next/image";
import Link from "next/link";

export function BrandLogo({ linked = false, light = false, size = "normal" }: { linked?: boolean; light?: boolean; size?: "normal" | "compact" | "mini" }) {
  const dimensions = {
    normal: { width: 220, height: 88, className: "w-[220px]" },
    compact: { width: 190, height: 76, className: "w-[190px]" },
    mini: { width: 40, height: 16, className: "w-10" },
  }[size];
  const logo = <Image src={light ? "/brand/white-pse-logo.png" : "/brand/pse-logo-refresh.png"} alt="PSE Institute School of Business" width={dimensions.width} height={dimensions.height} priority className={`block h-auto max-w-none shrink-0 object-contain ${dimensions.className}`} />;
  return linked ? <Link href="/" aria-label="PSE Institute home">{logo}</Link> : logo;
}
