import {
  confirmUpload,
  requestUploadUrl,
  type FileOwnerType,
  type UploadedFileRecord,
} from '@/lib/api/files';

const MEGABYTE = 1024 * 1024;

const EXTENSION_MIME_TYPES: Record<string, string> = {
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
  webp: 'image/webp',
  pdf: 'application/pdf',
  doc: 'application/msword',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
};

const OWNER_RULES: Record<
  FileOwnerType,
  { accept: string; maxBytes: number; maxLabel: string; mimeTypes: string[] }
> = {
  avatar: {
    accept: '.jpg,.jpeg,.png,.webp',
    maxBytes: 2 * MEGABYTE,
    maxLabel: '2 MB',
    mimeTypes: ['image/jpeg', 'image/png', 'image/webp'],
  },
  homework_attachment: {
    accept: '.jpg,.jpeg,.png,.webp,.pdf,.doc,.docx',
    maxBytes: 10 * MEGABYTE,
    maxLabel: '10 MB',
    mimeTypes: [
      'image/jpeg',
      'image/png',
      'image/webp',
      'application/pdf',
      'application/msword',
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    ],
  },
  homework_submission: {
    accept: '.jpg,.jpeg,.png,.webp,.pdf,.doc,.docx',
    maxBytes: 10 * MEGABYTE,
    maxLabel: '10 MB',
    mimeTypes: [
      'image/jpeg',
      'image/png',
      'image/webp',
      'application/pdf',
      'application/msword',
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    ],
  },
  message_attachment: {
    accept: '.jpg,.jpeg,.png,.webp,.pdf,.doc,.docx',
    maxBytes: 10 * MEGABYTE,
    maxLabel: '10 MB',
    mimeTypes: [
      'image/jpeg',
      'image/png',
      'image/webp',
      'application/pdf',
      'application/msword',
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    ],
  },
};

function normalizeMimeType(mimeType: string) {
  return mimeType.trim().toLowerCase();
}

function resolveBrowserMimeType(file: File) {
  const explicitMimeType = normalizeMimeType(file.type || '');
  if (explicitMimeType) {
    return explicitMimeType;
  }

  const extension = file.name.split('.').pop()?.toLowerCase() ?? '';
  return EXTENSION_MIME_TYPES[extension] ?? '';
}

async function uploadToSignedUrl(
  uploadUrl: string,
  method: string,
  headers: Record<string, string>,
  file: File,
) {
  const response = await fetch(uploadUrl, {
    method,
    headers,
    body: file,
  });

  if (!response.ok) {
    const body = await response.text().catch(() => '');
    throw new Error(body || `Upload failed with status ${response.status}`);
  }
}

export function getAcceptedFileTypes(ownerType: FileOwnerType) {
  return OWNER_RULES[ownerType].accept;
}

export function getUploadLimitLabel(ownerType: FileOwnerType) {
  return OWNER_RULES[ownerType].maxLabel;
}

export function formatFileSize(bytes: number) {
  if (bytes >= MEGABYTE) {
    return `${(bytes / MEGABYTE).toFixed(bytes >= 10 * MEGABYTE ? 0 : 1)} MB`;
  }
  if (bytes >= 1024) {
    return `${Math.round(bytes / 1024)} KB`;
  }
  return `${bytes} B`;
}

export function validateBrowserFile(file: File, ownerType: FileOwnerType): string | null {
  const rule = OWNER_RULES[ownerType];
  const mimeType = resolveBrowserMimeType(file);

  if (!rule.mimeTypes.includes(mimeType)) {
    return `${file.name}: unsupported file type.`;
  }

  if (file.size <= 0) {
    return `${file.name}: file is empty.`;
  }

  if (file.size > rule.maxBytes) {
    return `${file.name}: exceeds the ${rule.maxLabel} limit.`;
  }

  return null;
}

export async function uploadFileWithBackend(
  file: File,
  ownerType: FileOwnerType,
): Promise<UploadedFileRecord> {
  const mimeType = resolveBrowserMimeType(file);
  const validationError = validateBrowserFile(file, ownerType);
  if (validationError) {
    throw new Error(validationError);
  }

  const target = await requestUploadUrl({
    originalName: file.name,
    mimeType,
    fileSize: file.size,
    ownerType,
  });

  await uploadToSignedUrl(target.uploadUrl, target.method || 'PUT', target.headers ?? {}, file);

  return confirmUpload({
    ownerType,
    bucketName: target.bucketName,
    filePath: target.filePath,
    originalName: file.name,
    mimeType,
    fileSize: file.size,
  });
}

export async function uploadFilesWithBackend(
  files: File[] | FileList,
  ownerType: FileOwnerType,
): Promise<UploadedFileRecord[]> {
  const list = Array.from(files);
  const uploaded: UploadedFileRecord[] = [];

  for (const file of list) {
    uploaded.push(await uploadFileWithBackend(file, ownerType));
  }

  return uploaded;
}

export function mergeUploadedFiles(
  current: UploadedFileRecord[],
  next: UploadedFileRecord[],
): UploadedFileRecord[] {
  const byId = new Map<string, UploadedFileRecord>();

  for (const item of current) {
    byId.set(item.id, item);
  }
  for (const item of next) {
    byId.set(item.id, item);
  }

  return Array.from(byId.values());
}
