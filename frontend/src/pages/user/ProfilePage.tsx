import { FormEvent, useEffect, useState } from "react";
import Input from "../../components/ui/Input";
import Select from "../../components/ui/Select";
import Button from "../../components/ui/Button";
import PageState from "../../components/ui/PageState";
import { useAuth } from "../../hooks/useAuth";
import * as userService from "../../services/userService";

type Gender = "MALE" | "FEMALE";

export default function ProfilePage() {
  const { user, refreshProfile } = useAuth();
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [gender, setGender] = useState<Gender>("MALE");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!user) return;
    setFullName(user.fullName || "");
    setPhone(user.phone || "");
  }, [user]);

  if (!user) {
    return <PageState title="No profile data" description="Please login to view your profile." />;
  }

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    try {
      setLoading(true);
      setMessage(null);
      await userService.updateProfile({ fullName, phone, gender });
      await refreshProfile();
      setMessage("Profile updated successfully.");
    } catch (err) {
      setMessage(err instanceof Error ? err.message : "Profile update failed.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="mx-auto max-w-2xl rounded-3xl border border-brand-100 bg-white p-6 shadow-card">
      <h1 className="text-3xl font-black text-brand-900">My Profile</h1>
      <p className="mt-2 text-sm text-slate-600">Manage your account details and keep your booking data up to date.</p>

      <div className="mt-4 rounded-xl bg-brand-50 p-4 text-sm">
        <p>
          <span className="font-semibold text-brand-800">Email:</span> {user.email}
        </p>
        <p>
          <span className="font-semibold text-brand-800">Role:</span> {user.role}
        </p>
      </div>

      <form className="mt-6 space-y-4" onSubmit={onSubmit}>
        <Input label="Full Name" value={fullName} onChange={(e) => setFullName(e.target.value)} required />
        <Input label="Phone" value={phone} onChange={(e) => setPhone(e.target.value)} required />
        <Select
          label="Gender"
          value={gender}
          onChange={(e) => setGender(e.target.value as Gender)}
          options={[
            { label: "Male", value: "MALE" },
            { label: "Female", value: "FEMALE" },
          ]}
        />
        <Button isLoading={loading} type="submit">
          Save Profile
        </Button>
        {message ? <p className="rounded-xl bg-brand-50 p-3 text-sm text-brand-800">{message}</p> : null}
      </form>
    </section>
  );
}
