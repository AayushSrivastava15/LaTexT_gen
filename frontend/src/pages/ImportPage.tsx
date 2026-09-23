import React, { useEffect, useState, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { documentApi } from '@/lib/api/documentApi';
import { useEditorStore } from '@/app/store/editorStore';
import { ConversionProgress } from '@/components/upload/ConversionProgress';
import { ReconstructionStatus } from '@/components/upload/ReconstructionStatus';
import { useToast } from '@/components/ui/Toast';
import type { DocumentModel } from '@/types/document';
import { AlertCircle } from 'lucide-react';
import { Button } from '@/components/ui/Button';

export const ImportPage: React.FC = () => {
  const { conversionId } = useParams<{ conversionId: string }>();
  const [progress, setProgress] = useState(10);
  const [stage, setStage] = useState('Initializing import');
  const [doc, setDoc] = useState<DocumentModel | null>(null);
  const [confidence, setConfidence] = useState(0.88);
  const [warnings, setWarnings] = useState<string[]>([]);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const pollIntervalRef = useRef<NodeJS.Timeout | null>(null);
  const navigate = useNavigate();
  const { success, error } = useToast();
  const { setDocument, setConversionConfidence } = useEditorStore();

  useEffect(() => {
    if (!conversionId) return;

    pollIntervalRef.current = setInterval(async () => {
      try {
        const res = await documentApi.getConversionStatus(conversionId);
        if (res.progress !== undefined) setProgress(res.progress);
        if (res.stage) setStage(res.stage);

        if (res.status === 'COMPLETED') {
          if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
          setProgress(100);
          setStage('Completed');
          setConfidence(res.confidence || 0.88);
          setWarnings(res.warnings || []);

          const loadedDoc = await documentApi.getDocument(res.documentId);
          setDoc(loadedDoc);
          success('Import Complete', `Reconstructed "${loadedDoc.title}"`);
        } else if (res.status === 'FAILED') {
          if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
          setErrorMsg(res.message || 'Conversion failed.');
          error('Import Failed', res.message || 'Failed to convert PDF');
        }
      } catch (err: any) {
        console.warn('Poll error:', err);
      }
    }, 600);

    return () => {
      if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
    };
  }, [conversionId]);

  const handleOpenWorkspace = () => {
    if (!doc) return;
    setDocument(doc);
    setConversionConfidence(confidence);
    navigate(`/editor/${doc.id}`);
  };

  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl border border-slate-200/90 shadow-xl max-w-md w-full p-6">
        {errorMsg ? (
          <div className="text-center py-6 space-y-4">
            <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-rose-50 text-rose-600">
              <AlertCircle className="h-6 w-6" />
            </div>
            <h4 className="text-base font-bold text-slate-900">Import Failed</h4>
            <p className="text-xs text-rose-600">{errorMsg}</p>
            <Button variant="ghost" size="sm" onClick={() => navigate('/dashboard')}>
              Back to Dashboard
            </Button>
          </div>
        ) : doc ? (
          <ReconstructionStatus
            confidence={confidence}
            warnings={warnings}
            documentTitle={doc.title}
            onOpenWorkspace={handleOpenWorkspace}
          />
        ) : (
          <ConversionProgress progress={progress} stage={stage} />
        )}
      </div>
    </div>
  );
};
