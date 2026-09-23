import React, { useRef } from 'react';
import { PdfPage } from './PdfPage';

export interface PdfRendererProps {
  pdfDoc: any;
  currentPage: number;
  zoomLevel: number;
  className?: string;
}

export const PdfRenderer: React.FC<PdfRendererProps> = ({
  pdfDoc,
  currentPage,
  zoomLevel,
  className = '',
}) => {
  const containerRef = useRef<HTMLDivElement>(null);

  if (!pdfDoc) {
    return null;
  }

  return (
    <div
      ref={containerRef}
      className={`flex-1 overflow-auto p-6 flex justify-center items-start bg-slate-200/90 select-none ${className}`}
    >
      <PdfPage
        pdfDoc={pdfDoc}
        pageNumber={currentPage}
        zoomLevel={zoomLevel}
      />
    </div>
  );
};
