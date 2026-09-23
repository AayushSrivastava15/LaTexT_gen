import React, { useState, useEffect, useRef } from 'react';
import { UploadCloud, X, AlertCircle } from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { documentApi } from '@/lib/api/documentApi';
import { useToast } from '@/components/ui/Toast';
import { useNavigate } from 'react-router-dom';
import { useEditorStore } from '@/app/store/editorStore';
import { PdfDropzone } from './PdfDropzone';
import { ConversionProgress } from './ConversionProgress';
import { ReconstructionStatus } from './ReconstructionStatus';
import type { DocumentModel } from '@/types/document';

interface PdfUploadModalProps {
  isOpen: boolean;
  onClose: () => void;
}

type ModalStep = 'select' | 'converting' | 'completed' | 'failed';

export const PdfUploadModal: React.FC<PdfUploadModalProps> = ({ isOpen, onClose }) => {
  const [file, setFile] = useState<File | null>(null);
  const [step, setStep] = useState<ModalStep>('select');
  const [progress, setProgress] = useState(0);
  const [stage, setStage] = useState('Uploading');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [reconstructedDoc, setReconstructedDoc] = useState<DocumentModel | null>(null);
  const [confidence, setConfidence] = useState(0.88);
  const [warnings, setWarnings] = useState<string[]>([]);
  const [activeUploadId, setActiveUploadId] = useState<string | null>(null);

  const pollIntervalRef = useRef<NodeJS.Timeout | null>(null);
  const { success, error } = useToast();
  const navigate = useNavigate();
  const { setDocument, setOriginalPdfUrl, setConversionConfidence } = useEditorStore();

  useEffect(() => {
    return () => {
      if (pollIntervalRef.current) {
        clearInterval(pollIntervalRef.current);
      }
    };
  }, []);

  if (!isOpen) return null;

  const handleReset = () => {
    if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
    setFile(null);
    setStep('select');
    setProgress(0);
    setStage('Uploading');
    setErrorMessage(null);
    setReconstructedDoc(null);
    setActiveUploadId(null);
  };

  const handleClose = () => {
    handleReset();
    onClose();
  };

  const handleStartUploadAndConvert = async () => {
    if (!file) return;

    try {
      setStep('converting');
      setProgress(10);
      setStage('Uploading PDF');

      // 1. Upload to backend
      const uploadRes = await documentApi.uploadPdf(file);
      setActiveUploadId(uploadRes.uploadId);

      // Set original PDF URL in store immediately for comparison
      const originalPdfUrl = documentApi.getUploadedPdfUrl(uploadRes.uploadId);
      setOriginalPdfUrl(originalPdfUrl);

      // 2. Trigger conversion job
      setProgress(20);
      setStage('Creating conversion job');
      const convRes = await documentApi.createConversionJob(uploadRes.uploadId);
      const conversionId = convRes.conversionId;

      // 3. Poll conversion progress
      pollIntervalRef.current = setInterval(async () => {
        try {
          const statusRes = await documentApi.getConversionStatus(conversionId);

          if (statusRes.progress !== undefined) {
            setProgress(statusRes.progress);
          }
          if (statusRes.stage) {
            setStage(statusRes.stage);
          }

          if (statusRes.status === 'COMPLETED') {
            if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
            setProgress(100);
            setStage('Completed');
            setConfidence(statusRes.confidence || 0.88);
            setWarnings(statusRes.warnings || []);

            // Fetch the reconstructed DocumentModel
            const doc = await documentApi.getDocument(statusRes.documentId);
            setReconstructedDoc(doc);
            setStep('completed');
            success('Reconstruction Successful', `Reconstructed "${doc.title}"`);
          } else if (statusRes.status === 'FAILED') {
            if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
            setStep('failed');
            setErrorMessage(statusRes.message || 'PDF conversion could not be completed.');
            error('Conversion Failed', statusRes.message || 'Error converting PDF');
          }
        } catch (pollErr: any) {
          logPollError(pollErr);
        }
      }, 500);

    } catch (err: any) {
      if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
      setStep('failed');
      setErrorMessage(err.message || 'Failed to upload and convert PDF.');
      error('Upload Failed', err.message || 'Error uploading PDF');
    }
  };

  const logPollError = (err: any) => {
    console.warn('Poll error:', err);
  };

  const handleOpenWorkspace = () => {
    if (!reconstructedDoc) return;
    setDocument(reconstructedDoc);
    setConversionConfidence(confidence);
    handleClose();
    navigate(`/editor/${reconstructedDoc.id}`);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-xs p-4 animate-in fade-in duration-150">
      <div className="bg-white rounded-2xl border border-slate-200/90 shadow-2xl max-w-lg w-full overflow-hidden animate-in zoom-in-95 duration-150">
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-200/80">
          <div className="flex items-center gap-2.5">
            <div className="h-8 w-8 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center">
              <UploadCloud className="h-4.5 w-4.5" />
            </div>
            <div>
              <h3 className="font-semibold text-slate-900 text-sm">
                Reverse Overleaf PDF Reconstruction
              </h3>
              <p className="text-[11px] text-slate-500">
                Extract layout, hierarchy, and generate LaTeX
              </p>
            </div>
          </div>
          <button
            onClick={handleClose}
            className="text-slate-400 hover:text-slate-600 rounded-lg p-1.5 transition-colors"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Modal Body */}
        <div className="p-6">
          {step === 'select' && (
            <div className="space-y-4">
              <PdfDropzone
                selectedFile={file}
                onFileSelect={(selected) => setFile(selected)}
                onError={(msg) => error('File Validation', msg)}
              />

              <div className="bg-slate-50 rounded-xl p-3 border border-slate-200/70 text-xs text-slate-600 space-y-1">
                <p className="font-semibold text-slate-800">
                  How Reverse Overleaf Works:
                </p>
                <p className="text-[11px] leading-relaxed text-slate-500">
                  Your PDF will be analyzed using layout and geometry extraction to reconstruct editable headings, paragraphs, lists, and images directly into clean LaTeX.
                </p>
              </div>
            </div>
          )}

          {step === 'converting' && (
            <ConversionProgress
              progress={progress}
              stage={stage}
              fileName={file?.name}
            />
          )}

          {step === 'completed' && reconstructedDoc && (
            <ReconstructionStatus
              confidence={confidence}
              warnings={warnings}
              documentTitle={reconstructedDoc.title}
              onOpenWorkspace={handleOpenWorkspace}
            />
          )}

          {step === 'failed' && (
            <div className="py-6 text-center space-y-4 animate-in fade-in">
              <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-rose-50 text-rose-600">
                <AlertCircle className="h-6 w-6" />
              </div>
              <div className="space-y-1">
                <h4 className="text-base font-bold text-slate-900">
                  Reconstruction Failed
                </h4>
                <p className="text-xs text-rose-600 max-w-sm mx-auto">
                  {errorMessage || 'This PDF could not be processed.'}
                </p>
              </div>
              <div className="pt-2 flex justify-center gap-2">
                <Button variant="ghost" size="sm" onClick={handleReset}>
                  Try Another PDF
                </Button>
              </div>
            </div>
          )}
        </div>

        {/* Footer actions for 'select' step */}
        {step === 'select' && (
          <div className="flex items-center justify-end gap-2 px-6 py-4 bg-slate-50/80 border-t border-slate-200/80">
            <Button variant="ghost" size="sm" onClick={handleClose}>
              Cancel
            </Button>
            <Button
              variant="primary"
              size="sm"
              disabled={!file}
              onClick={handleStartUploadAndConvert}
            >
              Upload & Reconstruct
            </Button>
          </div>
        )}
      </div>
    </div>
  );
};
