import { Link } from "react-router-dom";
import type { RoomResponse } from "../types/api";
import Button from "./ui/Button";

interface Props {
  room: RoomResponse;
  showManageActions?: boolean;
  onEdit?: (room: RoomResponse) => void;
  onDelete?: (room: RoomResponse) => void;
}

export default function RoomCard({ room, showManageActions, onEdit, onDelete }: Props) {
  const cover = room.url?.[0] ?? "https://placehold.co/600x400?text=Room";

  return (
    <article className="overflow-hidden rounded-2xl border border-brand-100 bg-white shadow-card">
      <img src={cover} alt={room.roomNumber} className="h-52 w-full object-cover" />
      <div className="space-y-3 p-5">
        <div className="flex items-start justify-between gap-4">
          <div>
            <h3 className="text-xl font-bold text-brand-900">Room {room.roomNumber}</h3>
            <p className="text-sm text-slate-600">
              Floor {room.floor} • {room.roomType}
            </p>
          </div>
          <span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-bold text-brand-700">
            {room.roomStatus}
          </span>
        </div>

        <p className="line-clamp-2 text-sm text-slate-700">{room.description}</p>

        <div className="flex items-center justify-between">
          <p className="text-lg font-black text-brand-800">{room.pricePerNight.toLocaleString()} VND/night</p>
          <div className="flex gap-2">
            <Link to={`/rooms/${room.id}`}>
              <Button variant="secondary">Details</Button>
            </Link>
            {showManageActions ? (
              <>
                <Button variant="ghost" onClick={() => onEdit?.(room)}>
                  Edit
                </Button>
                <Button variant="danger" onClick={() => onDelete?.(room)}>
                  Delete
                </Button>
              </>
            ) : null}
          </div>
        </div>
      </div>
    </article>
  );
}
