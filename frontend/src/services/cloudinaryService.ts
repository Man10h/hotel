interface CloudinaryUploadResult {
  secure_url: string;
}

interface CloudinaryErrorResult {
  error?: {
    message?: string;
  };
}

export async function uploadImageToCloudinary(file: File): Promise<string> {
  const cloudName = String(import.meta.env.VITE_CLOUDINARY_CLOUD_NAME ?? "").trim();
  const uploadPreset = String(import.meta.env.VITE_CLOUDINARY_UPLOAD_PRESET ?? "unsigned_preset").trim() || "unsigned_preset";

  if (!cloudName) {
    throw new Error("Missing Cloudinary config. Set VITE_CLOUDINARY_CLOUD_NAME.");
  }

  const formData = new FormData();
  formData.append("file", file);
  formData.append("upload_preset", uploadPreset);

  const response = await fetch(`https://api.cloudinary.com/v1_1/${cloudName}/image/upload`, {
    method: "POST",
    body: formData,
  });

  if (!response.ok) {
    const errorData = (await response.json().catch(() => null)) as CloudinaryErrorResult | null;
    throw new Error(errorData?.error?.message || "Image upload failed");
  }

  const data = (await response.json()) as CloudinaryUploadResult;
  return data.secure_url;
}
