import { useState } from "react";
import Input from "./ui/Input";
import Select from "./ui/Select";
import Button from "./ui/Button";
import type { RoomSearchQuery } from "../types/api";

interface Props {
  onSearch: (payload: RoomSearchQuery) => Promise<void> | void;
  isLoading?: boolean;
}

const roomTypeOptions = [
  { label: "All types", value: "" },
  { label: "Single", value: "SINGLE" },
  { label: "Double", value: "DOUBLE" },
];

export default function RoomSearchForm({ onSearch, isLoading }: Props) {
  const [roomNumber, setRoomNumber] = useState("");
  const [pricePerNight, setPricePerNight] = useState("");
  const [floor, setFloor] = useState("");
  const [roomType, setRoomType] = useState("");

  return (
    <form
      className="grid gap-4 rounded-2xl border border-brand-100 bg-white/90 p-5 shadow-card md:grid-cols-4"
      onSubmit={async (event) => {
        event.preventDefault();
        const payload: RoomSearchQuery = {
          roomNumber: roomNumber.trim() || undefined,
          pricePerNight: pricePerNight ? Number(pricePerNight) : undefined,
          floor: floor ? Number(floor) : undefined,
          roomType: roomType || undefined,
        };
        await onSearch(payload);
      }}
    >
      <Input label="Room Number" placeholder="A101" value={roomNumber} onChange={(e) => setRoomNumber(e.target.value)} />
      <Input
        label="Max Price/Night"
        type="number"
        min={0}
        placeholder="500000"
        value={pricePerNight}
        onChange={(e) => setPricePerNight(e.target.value)}
      />
      <Input label="Floor" type="number" min={0} placeholder="2" value={floor} onChange={(e) => setFloor(e.target.value)} />
      <Select label="Room Type" value={roomType} onChange={(e) => setRoomType(e.target.value)} options={roomTypeOptions} />
      <div className="md:col-span-4 flex flex-wrap gap-3">
        <Button isLoading={isLoading} type="submit">
          Search Rooms
        </Button>
        <Button
          type="button"
          variant="secondary"
          onClick={async () => {
            setRoomNumber("");
            setPricePerNight("");
            setFloor("");
            setRoomType("");
            await onSearch({});
          }}
        >
          Reset
        </Button>
      </div>
    </form>
  );
}
