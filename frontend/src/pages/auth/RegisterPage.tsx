import { FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Input from "../../components/ui/Input";
import Button from "../../components/ui/Button";
import Select from "../../components/ui/Select";
import { useAuth } from "../../hooks/useAuth";

type Gender = "MALE" | "FEMALE";

export default function RegisterPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [gender, setGender] = useState<Gender>("MALE");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const { register } = useAuth();
  const navigate = useNavigate();

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    try {
      setLoading(true);
      setError(null);
      await register({
        email: email.trim(),
        password,
        fullName: fullName.trim(),
        phone: phone.trim(),
        gender,
      });
      navigate("/login");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Register failed.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mt-6">
      <h1 className="text-3xl font-black text-brand-900">Create account</h1>
      <p className="mt-2 text-sm text-slate-600">Get started and reserve your first room.</p>

      <form className="mt-6 space-y-4" onSubmit={onSubmit}>
        <Input label="Full Name" value={fullName} onChange={(e) => setFullName(e.target.value)} required />
        <Input label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        <Input label="Phone" value={phone} onChange={(e) => setPhone(e.target.value)} required />
        <Input
          label="Password"
          type="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />
        <Select
          label="Gender"
          value={gender}
          onChange={(e) => setGender(e.target.value as Gender)}
          options={[
            { label: "Male", value: "MALE" },
            { label: "Female", value: "FEMALE" },
          ]}
        />
        {error ? <p className="rounded-xl bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</p> : null}
        <Button isLoading={loading} className="w-full" type="submit">
          Register
        </Button>
      </form>

      <p className="mt-4 text-sm text-slate-700">
        Already registered?{" "}
        <Link to="/login" className="font-bold text-brand-700 hover:text-brand-900">
          Login
        </Link>
      </p>
    </div>
  );
}
