import type { InputHTMLAttributes } from "react";
import clsx from "clsx";

interface Props extends InputHTMLAttributes<HTMLInputElement> {
  label: string;
  error?: string | null;
}

export default function Input({ label, error, className, ...props }: Props) {
  return (
    <label className="flex flex-col gap-2 text-sm font-semibold text-slate-700">
      <span>{label}</span>
      <input
        className={clsx(
          "rounded-xl border border-slate-300 bg-white px-3 py-2 text-slate-900 outline-none transition focus:border-brand-400 focus:ring-2 focus:ring-brand-100",
          error && "border-red-400 focus:border-red-400 focus:ring-red-100",
          className
        )}
        {...props}
      />
      {error ? <span className="text-xs text-red-600">{error}</span> : null}
    </label>
  );
}
