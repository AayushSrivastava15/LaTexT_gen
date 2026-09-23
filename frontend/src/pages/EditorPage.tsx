import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { TopToolbar } from '@/components/layout/TopToolbar';
import { EditorWorkspace } from '@/components/editor/EditorWorkspace';
import { DocumentSettingsModal } from '@/components/document/DocumentSettingsModal';
import { useEditorStore } from '@/app/store/editorStore';
import { documentApi } from '@/lib/api/documentApi';

export const EditorPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const { setDocument, document } = useEditorStore();
  const [isSettingsOpen, setIsSettingsOpen] = useState(false);
  const [isLoading, setIsLoading] = useState(false);

  useEffect(() => {
    if (id && id !== document.id) {
      setIsLoading(true);
      documentApi
        .getDocument(id)
        .then((doc) => {
          setDocument(doc);
        })
        .finally(() => {
          setIsLoading(false);
        });
    }
  }, [id]);

  if (isLoading) {
    return (
      <div className="h-screen flex items-center justify-center bg-slate-50 text-slate-600 text-sm">
        Loading document workspace...
      </div>
    );
  }

  return (
    <div className="flex flex-col h-screen overflow-hidden bg-slate-100">
      {/* Top Application Toolbar */}
      <TopToolbar
        onOpenSettings={() => setIsSettingsOpen(true)}
      />

      {/* Three-Panel Resizable Workspace */}
      <EditorWorkspace />

      {/* Document Settings Modal */}
      <DocumentSettingsModal
        isOpen={isSettingsOpen}
        onClose={() => setIsSettingsOpen(false)}
      />
    </div>
  );
};
