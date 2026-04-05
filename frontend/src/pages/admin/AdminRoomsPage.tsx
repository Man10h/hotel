import { FormEvent, useEffect, useState } from "react";
import RoomCard from "../../components/RoomCard";
import Input from "../../components/ui/Input";
import Select from "../../components/ui/Select";
import Button from "../../components/ui/Button";
import PageState from "../../components/ui/PageState";
import * as roomService from "../../services/roomService";
import * as cloudinaryService from "../../services/cloudinaryService";
import type { RoomResponse } from "../../types/api";

interface RoomFormState {
  roomNumber: string;
  pricePerNight: string;
  floor: string;
  description: string;
  roomType: string;
  imageUrl: string;
}

const initialForm: RoomFormState = {
  roomNumber: "",
  pricePerNight: "",
  floor: "",
  description: "",
  roomType: "SINGLE",
  imageUrl: "",
};

export default function AdminRoomsPage() {
  const [rooms, setRooms] = useState<RoomResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [editingRoom, setEditingRoom] = useState<RoomResponse | null>(null);
  const [form, setForm] = useState<RoomFormState>(initialForm);

  const loadRooms = async () => {
    try {
      setLoading(true);
      setError(null);
      const response = await roomService.getRooms(0, 100);
      const safeRooms = (response.content ?? []).filter((room): room is RoomResponse => Boolean(room));
      setRooms(safeRooms);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Cannot load rooms.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadRooms();
  }, []);

  const resetForm = () => {
    setEditingRoom(null);
    setForm(initialForm);
  };

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    try {
      setSaving(true);
      setMessage(null);
      const payload = {
        roomNumber: form.roomNumber.trim(),
        pricePerNight: Number(form.pricePerNight),
        floor: Number(form.floor),
        description: form.description.trim(),
        roomType: form.roomType,
      };
      if (editingRoom) {
        await roomService.updateRoom(editingRoom.id, payload);
        setMessage(`Room ${editingRoom.roomNumber} updated successfully.`);
      } else {
        await roomService.createRoom({
          ...payload,
          url: form.imageUrl ? [form.imageUrl] : [],
        });
        setMessage(`Room ${form.roomNumber} created successfully.`);
      }
      resetForm();
      await loadRooms();
    } catch (err) {
      setMessage(err instanceof Error ? err.message : "Cannot save room.");
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <PageState title="Loading rooms..." />;
  if (error) return <PageState title="Could not load room data" description={error} />;

  return (
    <section className="space-y-6">
      <h1 className="text-3xl font-black text-brand-900">Manage Rooms</h1>

      <form
        className="grid gap-4 rounded-3xl border border-brand-100 bg-white p-6 shadow-card md:grid-cols-2"
        onSubmit={onSubmit}
      >
        <Input
          label="Room Number"
          value={form.roomNumber}
          onChange={(e) => setForm((prev) => ({ ...prev, roomNumber: e.target.value }))}
          required
        />
        <Input
          label="Price per Night"
          type="number"
          min={0}
          value={form.pricePerNight}
          onChange={(e) => setForm((prev) => ({ ...prev, pricePerNight: e.target.value }))}
          required
        />
        <Input
          label="Floor"
          type="number"
          min={0}
          value={form.floor}
          onChange={(e) => setForm((prev) => ({ ...prev, floor: e.target.value }))}
          required
        />
        <Select
          label="Room Type"
          value={form.roomType}
          onChange={(e) => setForm((prev) => ({ ...prev, roomType: e.target.value }))}
          options={[
            { label: "Single", value: "SINGLE" },
            { label: "Double", value: "DOUBLE" },
          ]}
        />
        <label className="md:col-span-2 flex flex-col gap-2 text-sm font-semibold text-slate-700">
          <span>Description</span>
          <textarea
            className="min-h-[100px] rounded-xl border border-slate-300 px-3 py-2 outline-none transition focus:border-brand-400 focus:ring-2 focus:ring-brand-100"
            value={form.description}
            onChange={(e) => setForm((prev) => ({ ...prev, description: e.target.value }))}
            required
          />
        </label>

        <Input
          label="Image URL"
          value={form.imageUrl}
          onChange={(e) => setForm((prev) => ({ ...prev, imageUrl: e.target.value }))}
          placeholder="Uploaded image URL will appear here"
        />

        <div className="flex items-end">
          <input
            id="image-upload"
            type="file"
            accept="image/*"
            className="hidden"
            onChange={async (event) => {
              const file = event.target.files?.[0];
              if (!file) return;
              try {
                setUploading(true);
                setMessage(null);
                const imageUrl = await cloudinaryService.uploadImageToCloudinary(file);
                setForm((prev) => ({ ...prev, imageUrl }));
                setMessage("Image uploaded to Cloudinary.");
              } catch (err) {
                setMessage(err instanceof Error ? err.message : "Image upload failed.");
              } finally {
                setUploading(false);
              }
            }}
          />
          <Button type="button" variant="secondary" isLoading={uploading} onClick={() => document.getElementById("image-upload")?.click()}>
            Upload Image
          </Button>
        </div>

        <div className="md:col-span-2 flex gap-3">
          <Button type="submit" isLoading={saving}>
            {editingRoom ? "Update Room" : "Add Room"}
          </Button>
          <Button type="button" variant="secondary" onClick={resetForm}>
            Clear
          </Button>
        </div>
        {message ? <p className="md:col-span-2 rounded-xl bg-brand-50 p-3 text-sm text-brand-800">{message}</p> : null}
      </form>

      <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
        {rooms.map((room) => (
          <RoomCard
            key={room.id}
            room={room}
            showManageActions
            onEdit={(selected) => {
              setEditingRoom(selected);
              setForm({
                roomNumber: selected.roomNumber,
                pricePerNight: String(selected.pricePerNight),
                floor: String(selected.floor),
                description: selected.description,
                roomType: selected.roomType,
                imageUrl: selected.url?.[0] ?? "",
              });
            }}
            onDelete={async (selected) => {
              try {
                await roomService.deleteRoom(selected.id);
                setMessage(`Room ${selected.roomNumber} deleted successfully.`);
                await loadRooms();
              } catch (err) {
                setMessage(err instanceof Error ? err.message : "Delete room failed.");
              }
            }}
          />
        ))}
      </div>
    </section>
  );
}
