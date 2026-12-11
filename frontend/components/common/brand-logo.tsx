import Image from "next/image";
import Link from "next/link";

export function BrandLogo({ linked = false }: { linked?: boolean }) {
  const logo = <Image src="/brand/pse-logo.png" alt="PSE Institute School of Business" width={225} height={64} priority className="h-auto w-48 sm:w-56" />;
  return linked ? <Link href="/" aria-label="PSE Institute home">{logo}</Link> : logo;
}
