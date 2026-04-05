interface Props {
  title: string;
  description?: string;
}

export default function PageState({ title, description }: Props) {
  return (
    <div className="rounded-2xl border border-dashed border-brand-300 bg-white/80 p-8 text-center shadow-card">
      <h3 className="text-xl font-extrabold text-brand-900">{title}</h3>
      {description ? <p className="mt-2 text-slate-600">{description}</p> : null}
    </div>
  );
}
