import { Link } from "react-router-dom";
import Button from "../components/ui/Button";

export default function NotFoundPage() {
  return (
    <section className="mx-auto flex max-w-xl flex-col items-center rounded-3xl border border-brand-100 bg-white px-6 py-12 text-center shadow-card">
      <h1 className="text-5xl font-black text-brand-900">404</h1>
      <p className="mt-3 text-slate-700">The page you are looking for does not exist.</p>
      <Link to="/" className="mt-6">
        <Button>Back Home</Button>
      </Link>
    </section>
  );
}
