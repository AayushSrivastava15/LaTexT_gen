import React, { useRef } from 'react';
import { UploadCloud, File, AlertCircle } from 'lucide-react';

interface PdfDropzoneProps {
  selectedFile: File | null;
  onFileSelect: (file: File) => void;
  onError: (msg: string) => void;
  disabled?: boolean;
}

export const PdfDropzone: React.FC<PdfDropzoneProps> = ({
  selectedFile,
  onFileSelect,
  onError,
  disabled = false,
}) => {
  const fileInputRef = useRef<HTMLInputElement>(null);

  const validateAndPass = (file: File) => {
    if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
      onError('Only PDF files (.pdf) are supported.');
      return;
    }
    if (file.size > 20 * 1024 * 1024) {
      onError('File size exceeds the 20 MB limit.');
      return;
    }
    onFileSelect(file);
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      validateAndPass(e.target.files[0]);
    }
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    if (disabled) return;
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      validateAndPass(e.dataTransfer.files[0]);
    }
  };

  return (
    <div
      onDragOver={(e) => e.preventDefault()}
      onDrop={handleDrop}
      onClick={() => !disabled && fileInputRef.current?.click()}
      className={`border-2 border-dashed rounded-xl p-8 text-center transition-all cursor-pointer ${
        disabled
          ? 'opacity-60 cursor-not-allowed border-slate-200 bg-slate-50'
          : selectedFile
          ? 'border-indigo-500 bg-indigo-50/40 ring-2 ring-indigo-500/10'
          : 'border-slate-300 hover:border-indigo-400 hover:bg-slate-50/80'
      }`}
    >
      <input
        ref={fileInputRef}
        type="file"
        accept="application/pdf"
        disabled={disabled}
        onChange={handleFileChange}
        className="hidden"
      />

      <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-indigo-50 text-indigo-600 mb-3.5 shadow-xs">
        <UploadCloud className="h-7 w-7" />
      </div>

      {selectedFile ? (
        <div className="space-y-1.5 animate-in fade-in zoom-in-95">
          <p className="text-sm font-semibold text-slate-900 flex items-center justify-center gap-1.5">
            <File className="h-4 w-4 text-indigo-600" />
            {selectedFile.name}
          </p>
          <p className="text-xs text-slate-500">
            {(selectedFile.size / (1024 * 1024)).toFixed(2)} MB • Ready to upload & reconstruct
          </p>
        </div>
      ) : (
        <div className="space-y-1.5">
          <p className="text-sm font-semibold text-slate-800">
            Drag & drop your PDF here
          </p>
          <p className="text-xs text-slate-500">
            or <span className="text-indigo-600 font-medium underline underline-offset-2">browse files</span> from your computer
          </p>
          <p className="text-[11px] text-slate-400 pt-1">
            PDF only • Max 20 MB
          </p>
        </div>
      )}
    </div>
  );
};
