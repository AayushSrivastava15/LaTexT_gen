import React from 'react';
import { CheckCircle2, AlertTriangle, ArrowRight, Sparkles } from 'lucide-react';
import { Button } from '@/components/ui/Button';

interface ReconstructionStatusProps {
  confidence: number;
  warnings?: string[];
  documentTitle: string;
  onOpenWorkspace: () => void;
}

export const ReconstructionStatus: React.FC<ReconstructionStatusProps> = ({
  confidence,
  warnings = [],
  documentTitle,
  onOpenWorkspace,
}) => {
  const percentage = Math.round(confidence * 100);
  const isHighQuality = percentage >= 80;
  const isModerateQuality = percentage >= 60 && percentage < 80;

  return (
    <div className="py-4 space-y-5 animate-in fade-in zoom-in-95">
      {/* Success Badge */}
      <div className="text-center space-y-2">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-emerald-50 text-emerald-600">
          <CheckCircle2 className="h-6 w-6" />
        </div>
        <h4 className="text-base font-bold text-slate-900">
          Reconstruction Complete
        </h4>
        <p className="text-xs text-slate-500">
          <span className="font-semibold text-slate-700">{documentTitle}</span> is ready for editing
        </p>
      </div>

      {/* Confidence Pill */}
      <div className="bg-slate-50 rounded-xl p-3.5 border border-slate-200/80 flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-indigo-600" />
          <span className="text-xs font-medium text-slate-700">Reconstruction Quality</span>
        </div>
        <span
          className={`text-xs px-2.5 py-1 rounded-full font-semibold font-mono ${
            isHighQuality
              ? 'bg-emerald-100 text-emerald-800'
              : isModerateQuality
              ? 'bg-amber-100 text-amber-800'
              : 'bg-rose-100 text-rose-800'
          }`}
        >
          {isHighQuality ? 'Good' : 'Moderate'} • {percentage}%
        </span>
      </div>

      {/* Conversion Warnings if any */}
      {warnings.length > 0 && (
        <div className="bg-amber-50/60 border border-amber-200/70 rounded-xl p-3.5 space-y-1.5 text-xs text-amber-900">
          <div className="flex items-center gap-1.5 font-semibold text-amber-800">
            <AlertTriangle className="h-4 w-4 text-amber-600" />
            <span>Reconstruction Notes:</span>
          </div>
          <ul className="list-disc pl-5 space-y-1 text-amber-800/90 text-[11px]">
            {warnings.map((w, idx) => (
              <li key={idx}>{w}</li>
            ))}
          </ul>
        </div>
      )}

      {/* Action Button */}
      <div className="pt-2">
        <Button
          variant="primary"
          className="w-full justify-center"
          onClick={onOpenWorkspace}
          rightIcon={<ArrowRight className="h-4 w-4" />}
        >
          Open in Editor Workspace
        </Button>
      </div>
    </div>
  );
};
