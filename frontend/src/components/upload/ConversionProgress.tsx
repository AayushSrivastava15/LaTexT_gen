import React from 'react';
import { Loader2, CheckCircle2, Clock } from 'lucide-react';

interface ConversionProgressProps {
  progress: number;
  stage: string;
  fileName?: string;
}

export const ConversionProgress: React.FC<ConversionProgressProps> = ({
  progress,
  stage,
  fileName,
}) => {
  const stages = [
    { label: 'Upload', target: 10 },
    { label: 'Validate', target: 20 },
    { label: 'Analyze PDF', target: 35 },
    { label: 'Extract Layout', target: 55 },
    { label: 'Reconstruct AST', target: 70 },
    { label: 'Generate LaTeX', target: 85 },
  ];

  return (
    <div className="py-6 space-y-6">
      {/* Title & Stage */}
      <div className="text-center space-y-2">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-indigo-50 text-indigo-600 mb-2">
          <Loader2 className="h-6 w-6 animate-spin" />
        </div>
        <h4 className="text-base font-bold text-slate-900">
          Reconstructing Document...
        </h4>
        <p className="text-xs text-slate-500 max-w-sm mx-auto">
          {fileName ? `Processing ${fileName}` : 'Analyzing document hierarchy & geometry'}
        </p>
      </div>

      {/* Progress Bar */}
      <div className="space-y-2">
        <div className="flex items-center justify-between text-xs font-medium text-slate-700">
          <span className="flex items-center gap-1.5 font-mono text-indigo-600">
            <span className="h-2 w-2 rounded-full bg-indigo-600 animate-pulse" />
            {stage || 'Processing...'}
          </span>
          <span className="font-mono text-slate-500">{progress}%</span>
        </div>

        <div className="h-2.5 w-full bg-slate-100 rounded-full overflow-hidden border border-slate-200">
          <div
            className="h-full bg-linear-to-r from-indigo-500 to-indigo-600 rounded-full transition-all duration-300 ease-out"
            style={{ width: `${Math.max(5, progress)}%` }}
          />
        </div>
      </div>

      {/* Mini Stages Steps */}
      <div className="grid grid-cols-6 gap-1 pt-2">
        {stages.map((st, i) => {
          const isDone = progress >= st.target;
          const isCurrent = progress < st.target && (i === 0 || progress >= stages[i - 1].target);

          return (
            <div key={st.label} className="text-center space-y-1">
              <div
                className={`h-1.5 rounded-full transition-colors ${
                  isDone
                    ? 'bg-emerald-500'
                    : isCurrent
                    ? 'bg-indigo-500 animate-pulse'
                    : 'bg-slate-200'
                }`}
              />
              <span
                className={`text-[10px] block truncate ${
                  isDone
                    ? 'text-emerald-700 font-medium'
                    : isCurrent
                    ? 'text-indigo-600 font-semibold'
                    : 'text-slate-400'
                }`}
              >
                {st.label}
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
};
