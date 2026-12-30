import React, { useState, useRef, useEffect, useCallback } from 'react';
import { createPortal } from 'react-dom';
import { clsx } from 'clsx';

export interface TooltipProps {
  content: string;
  description?: string;
  shortcut?: string;
  position?: 'top' | 'bottom' | 'left' | 'right';
  children: React.ReactElement;
  delay?: number;
}

interface Coords {
  top: number;
  left: number;
  placement: 'top' | 'bottom' | 'left' | 'right';
}

export const Tooltip: React.FC<TooltipProps> = ({
  content,
  description,
  shortcut,
  position = 'bottom',
  children,
  delay = 160,
}) => {
  const [isVisible, setIsVisible] = useState(false);
  const [coords, setCoords] = useState<Coords>({ top: 0, left: 0, placement: position });
  const triggerRef = useRef<HTMLSpanElement>(null);
  const tooltipRef = useRef<HTMLDivElement>(null);
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const updatePosition = useCallback(() => {
    const triggerEl = triggerRef.current;
    if (!triggerEl) return;

    const rect = triggerEl.getBoundingClientRect();
    const gap = 8;
    const vw = window.innerWidth;
    const vh = window.innerHeight;
    const estWidth = tooltipRef.current?.offsetWidth || (description ? 220 : 140);
    const estHeight = tooltipRef.current?.offsetHeight || (description ? 54 : 30);

    let placement = position;
    if (placement === 'top' && rect.top - estHeight - gap < 8) {
      placement = 'bottom';
    } else if (placement === 'bottom' && rect.bottom + estHeight + gap > vh - 8) {
      placement = 'top';
    } else if (placement === 'left' && rect.left - estWidth - gap < 8) {
      placement = 'right';
    } else if (placement === 'right' && rect.right + estWidth + gap > vw - 8) {
      placement = 'left';
    }

    let top = 0;
    let left = 0;

    if (placement === 'top') {
      top = rect.top - estHeight - gap;
      left = rect.left + rect.width / 2 - estWidth / 2;
    } else if (placement === 'bottom') {
      top = rect.bottom + gap;
      left = rect.left + rect.width / 2 - estWidth / 2;
    } else if (placement === 'left') {
      top = rect.top + rect.height / 2 - estHeight / 2;
      left = rect.left - estWidth - gap;
    } else {
      top = rect.top + rect.height / 2 - estHeight / 2;
      left = rect.right + gap;
    }

    left = Math.max(12, Math.min(vw - estWidth - 12, left));
    top = Math.max(8, Math.min(vh - estHeight - 8, top));

    setCoords({ top, left, placement });
  }, [position, description]);

  const handleShow = () => {
    if (timerRef.current) clearTimeout(timerRef.current);
    timerRef.current = setTimeout(() => {
      updatePosition();
      setIsVisible(true);
    }, delay);
  };

  const handleHide = () => {
    if (timerRef.current) {
      clearTimeout(timerRef.current);
      timerRef.current = null;
    }
    setIsVisible(false);
  };

  useEffect(() => {
    if (!isVisible) return;
    updatePosition();
    const raf = requestAnimationFrame(updatePosition);
    window.addEventListener('scroll', handleHide, true);
    window.addEventListener('resize', handleHide);
    return () => {
      cancelAnimationFrame(raf);
      window.removeEventListener('scroll', handleHide, true);
      window.removeEventListener('resize', handleHide);
    };
  }, [isVisible, updatePosition]);

  useEffect(() => {
    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
    };
  }, []);

  return (
    <>
      <span
        ref={triggerRef}
        className="inline-flex items-center"
        onMouseEnter={handleShow}
        onMouseLeave={handleHide}
        onFocus={handleShow}
        onBlur={handleHide}
        onMouseDown={handleHide}
      >
        {children}
      </span>
      {isVisible &&
        typeof document !== 'undefined' &&
        createPortal(
          <div
            ref={tooltipRef}
            role="tooltip"
            style={{ top: coords.top, left: coords.left }}
            className={clsx(
              'fixed z-[9999] pointer-events-none max-w-[240px] rounded-lg border border-slate-700/80 bg-slate-900/95 px-2.5 py-1.5 text-left shadow-xl backdrop-blur-xs transition-opacity duration-100'
            )}
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-[11px] font-semibold text-white leading-tight whitespace-nowrap">
                {content}
              </span>
              {shortcut && (
                <kbd className="rounded bg-slate-800 border border-slate-700 px-1 py-0.5 font-mono text-[9px] font-medium text-slate-300 leading-none shrink-0">
                  {shortcut}
                </kbd>
              )}
            </div>
            {description && (
              <p className="mt-0.5 text-[11px] font-normal text-slate-300 leading-snug">
                {description}
              </p>
            )}
          </div>,
          document.body
        )}
    </>
  );
};
