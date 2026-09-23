import React, { useRef, useEffect, useState } from 'react';
import { Loader2 } from 'lucide-react';

export interface PdfPageProps {
  pdfDoc: any;
  pageNumber: number;
  zoomLevel: number;
  className?: string;
}

export const PdfPage: React.FC<PdfPageProps> = ({
  pdfDoc,
  pageNumber,
  zoomLevel,
  className = '',
}) => {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const renderTaskRef = useRef<any>(null);
  const [isRendering, setIsRendering] = useState(false);

  useEffect(() => {
    if (!pdfDoc || !canvasRef.current) return;

    let isCancelled = false;
    setIsRendering(true);

    // Cancel any active render task
    if (renderTaskRef.current) {
      renderTaskRef.current.cancel();
      renderTaskRef.current = null;
    }

    pdfDoc.getPage(pageNumber).then((page: any) => {
      if (isCancelled || !canvasRef.current) return;

      const dpr = typeof window !== 'undefined' ? (window.devicePixelRatio || 1) : 1;
      const baseScale = (zoomLevel / 100) * 1.5;
      const viewport = page.getViewport({ scale: baseScale });

      const canvas = canvasRef.current;
      const context = canvas.getContext('2d', { alpha: false });
      if (!context) return;

      // High-DPI buffer scaling
      canvas.width = Math.floor(viewport.width * dpr);
      canvas.height = Math.floor(viewport.height * dpr);
      canvas.style.width = `${Math.floor(viewport.width)}px`;
      canvas.style.height = `${Math.floor(viewport.height)}px`;

      context.setTransform(1, 0, 0, 1, 0, 0); // reset transform before scale
      context.scale(dpr, dpr);

      const renderContext = {
        canvasContext: context,
        viewport,
      };

      const renderTask = page.render(renderContext);
      renderTaskRef.current = renderTask;

      renderTask.promise
        .then(() => {
          if (!isCancelled) {
            setIsRendering(false);
          }
        })
        .catch((err: any) => {
          if (err?.name !== 'RenderingCancelledException') {
            console.debug('PDF page render error:', err);
          }
          if (!isCancelled) {
            setIsRendering(false);
          }
        });
    }).catch((err: any) => {
      console.debug('Failed to get PDF page:', err);
      if (!isCancelled) {
        setIsRendering(false);
      }
    });

    return () => {
      isCancelled = true;
      if (renderTaskRef.current) {
        renderTaskRef.current.cancel();
        renderTaskRef.current = null;
      }
    };
  }, [pdfDoc, pageNumber, zoomLevel]);

  return (
    <div className={`relative flex flex-col items-center ${className}`}>
      {/* Subtle rendering indicator */}
      {isRendering && (
        <div className="absolute top-3 right-3 bg-slate-900/75 backdrop-blur-xs text-white text-[11px] px-2.5 py-1 rounded-md flex items-center gap-1.5 shadow-md z-10 animate-fade-in pointer-events-none">
          <Loader2 className="h-3.5 w-3.5 animate-spin text-indigo-400" />
          <span>Rendering...</span>
        </div>
      )}

      {/* High-DPI Paper Surface Canvas */}
      <canvas
        ref={canvasRef}
        className="bg-white rounded-xs border border-slate-300 shadow-paper-lg transition-transform duration-100"
      />
    </div>
  );
};
