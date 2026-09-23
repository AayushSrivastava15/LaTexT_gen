import React from 'react';
import { FileText, Star, Clock, MoreVertical, ArrowUpRight } from 'lucide-react';
import { Card } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import type { DocumentSummary } from '@/types/document';
import { Link } from 'react-router-dom';

interface DocumentCardProps {
  document: DocumentSummary;
  onToggleFavorite?: (id: string, e: React.MouseEvent) => void;
  onDelete?: (id: string, e: React.MouseEvent) => void;
}

export const DocumentCard: React.FC<DocumentCardProps> = ({
  document,
  onToggleFavorite,
  onDelete,
}) => {
  const statusVariants: Record<string, 'success' | 'warning' | 'default'> = {
    compiled: 'success',
    draft: 'default',
    syncing: 'warning',
  };

  return (
    <Link to={`/editor/${document.id}`} className="group block">
      <Card className="p-4 hover:border-indigo-300 hover:shadow-md transition-all flex flex-col justify-between h-44 relative bg-white">
        {/* Top: Icon, Title, Favorite */}
        <div>
          <div className="flex items-start justify-between mb-2.5">
            <div className="h-9 w-9 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center group-hover:bg-indigo-600 group-hover:text-white transition-colors">
              <FileText className="h-5 w-5" />
            </div>

            <button
              onClick={(e) => {
                e.preventDefault();
                e.stopPropagation();
                onToggleFavorite?.(document.id, e);
              }}
              className={`p-1.5 rounded-full hover:bg-slate-100 transition-colors ${
                document.favorite ? 'text-amber-500 fill-amber-500' : 'text-slate-300 hover:text-slate-500'
              }`}
            >
              <Star className="h-4 w-4" fill={document.favorite ? 'currentColor' : 'none'} />
            </button>
          </div>

          <h3 className="font-semibold text-sm text-slate-900 group-hover:text-indigo-600 transition-colors line-clamp-1">
            {document.title}
          </h3>
          <p className="text-xs text-slate-500 mt-0.5">{document.type}</p>
        </div>

        {/* Bottom: Status, Time, Open indicator */}
        <div className="pt-3 border-t border-slate-100 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Badge variant={statusVariants[document.status] || 'default'} className="text-[10px] capitalize">
              {document.status}
            </Badge>
            <span className="text-[11px] text-slate-400 flex items-center gap-1">
              <Clock className="h-3 w-3" />
              {document.updatedAt}
            </span>
          </div>

          <span className="opacity-0 group-hover:opacity-100 transition-opacity text-indigo-600">
            <ArrowUpRight className="h-4 w-4" />
          </span>
        </div>
      </Card>
    </Link>
  );
};
