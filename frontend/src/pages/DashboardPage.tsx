import React, { useState, useEffect } from 'react';
import { 
  Home, 
  FileText, 
  LayoutTemplate, 
  Clock, 
  Star, 
  Trash2, 
  Settings, 
  Search, 
  Plus, 
  UploadCloud, 
  SlidersHorizontal,
  FolderOpen,
  ArrowRight,
  Sparkles,
  ChevronRight
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { DocumentCard } from '@/components/document/DocumentCard';
import { PdfUploadModal } from '@/components/upload/PdfUploadModal';
import { TEMPLATES, createDocumentFromTemplate } from '@/constants/templates';
import { documentApi } from '@/lib/api/documentApi';
import type { DocumentSummary } from '@/types/document';
import { useEditorStore } from '@/app/store/editorStore';
import { useAuth } from '@/app/providers/AuthProvider';
import { useNavigate, Link } from 'react-router-dom';
import { useToast } from '@/components/ui/Toast';
import { LogOut } from 'lucide-react';

type NavTab = 'home' | 'my-documents' | 'templates' | 'recent' | 'starred' | 'trash' | 'settings';

export const DashboardPage: React.FC = () => {
  const [activeTab, setActiveTab] = useState<NavTab>('home');
  const [searchQuery, setSearchQuery] = useState('');
  const [documents, setDocuments] = useState<DocumentSummary[]>([]);
  const [isUploadModalOpen, setIsUploadModalOpen] = useState(false);
  const [isLoading, setIsLoading] = useState(true);

  const { setDocument } = useEditorStore();
  const { user, signOut } = useAuth();
  const navigate = useNavigate();
  const { success, info } = useToast();

  const handleSignOut = async () => {
    await signOut();
    navigate('/login');
  };

  useEffect(() => {
    const loadDocs = async () => {
      try {
        const docs = await documentApi.getDocuments();
        setDocuments(docs);
      } finally {
        setIsLoading(false);
      }
    };
    loadDocs();
  }, []);

  const handleCreateDocument = async (templateId: string = 'blank') => {
    const newDoc = await documentApi.createDocument(templateId);
    setDocument(newDoc);
    success('Document Created', `Started new ${newDoc.title}`);
    navigate(`/editor/${newDoc.id}`);
  };

  const handleToggleFavorite = (id: string) => {
    setDocuments((prev) =>
      prev.map((d) => (d.id === id ? { ...d, favorite: !d.favorite } : d))
    );
  };

  // Filter documents based on search and active tab
  const filteredDocuments = documents.filter((doc) => {
    const matchesSearch = doc.title.toLowerCase().includes(searchQuery.toLowerCase()) ||
                          doc.type.toLowerCase().includes(searchQuery.toLowerCase());
    if (!matchesSearch) return false;

    if (activeTab === 'starred') return doc.favorite;
    if (activeTab === 'recent') return true;
    return true;
  });

  return (
    <div className="flex h-screen bg-slate-50 text-slate-900 select-none overflow-hidden">
      {/* Sidebar Navigation */}
      <aside className="w-64 bg-white border-r border-slate-200/90 flex flex-col justify-between shrink-0">
        <div>
          {/* Logo Brand */}
          <div className="h-16 px-6 flex items-center gap-3 border-b border-slate-100">
            <Link to="/" className="flex items-center gap-3">
              <div className="h-8 w-8 rounded-lg bg-indigo-600 text-white flex items-center justify-center font-bold text-base shadow-sm">
                <span className="font-mono">R</span>
              </div>
              <span className="font-bold text-base tracking-tight text-slate-950">
                Reverse<span className="text-indigo-600 font-medium">Overleaf</span>
              </span>
            </Link>
          </div>

          {/* Quick Action Button in Sidebar */}
          <div className="p-4">
            <Button
              variant="primary"
              className="w-full justify-start gap-2 shadow-xs"
              onClick={() => handleCreateDocument('blank')}
              leftIcon={<Plus className="h-4 w-4" />}
            >
              New Document
            </Button>
          </div>

          {/* Nav Links */}
          <nav className="px-3 space-y-1 text-sm font-medium">
            {[
              { id: 'home', label: 'Home', icon: Home },
              { id: 'my-documents', label: 'My Documents', icon: FileText },
              { id: 'templates', label: 'Templates', icon: LayoutTemplate },
              { id: 'recent', label: 'Recent', icon: Clock },
              { id: 'starred', label: 'Starred', icon: Star },
              { id: 'trash', label: 'Trash', icon: Trash2 },
            ].map((item) => (
              <button
                key={item.id}
                onClick={() => setActiveTab(item.id as NavTab)}
                className={`w-full flex items-center gap-3 px-3 py-2 rounded-lg text-left transition-colors ${
                  activeTab === item.id
                    ? 'bg-indigo-50 text-indigo-700 font-semibold'
                    : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100/70'
                }`}
              >
                <item.icon className={`h-4 w-4 ${activeTab === item.id ? 'text-indigo-600' : 'text-slate-400'}`} />
                <span>{item.label}</span>
              </button>
            ))}
          </nav>
        </div>

        {/* Sidebar Footer: Settings & Storage Info */}
        <div className="p-4 border-t border-slate-200/80 space-y-3">
          <button
            onClick={() => setActiveTab('settings')}
            className={`w-full flex items-center gap-3 px-3 py-2 rounded-lg text-left text-sm font-medium transition-colors ${
              activeTab === 'settings'
                ? 'bg-indigo-50 text-indigo-700 font-semibold'
                : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100/70'
            }`}
          >
            <Settings className="h-4 w-4 text-slate-400" />
            <span>Settings</span>
          </button>

          <div className="bg-slate-50 p-2.5 rounded-lg border border-slate-200/80 text-[11px] text-slate-500">
            <div className="flex justify-between mb-1">
              <span>Firestore Storage</span>
              <span className="font-semibold text-slate-700">{documents.length} docs</span>
            </div>
            <div className="w-full h-1.5 bg-slate-200 rounded-full overflow-hidden">
              <div className="h-full bg-indigo-600 rounded-full w-[5%]" />
            </div>
            <p className="text-[10px] text-slate-400 mt-1">1 GiB Spark tier · AES-256-GCM</p>
          </div>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col overflow-hidden">
        {/* Top Header Bar */}
        <header className="h-16 bg-white border-b border-slate-200/90 px-8 flex items-center justify-between shrink-0">
          {/* Search Bar */}
          <div className="max-w-md w-full">
            <Input
              type="text"
              placeholder="Search documents, templates..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              leftIcon={<Search className="h-4 w-4" />}
            />
          </div>

          {/* Top Actions: New Document, Upload PDF, User Profile */}
          <div className="flex items-center gap-3">
            <Button
              variant="outline"
              size="sm"
              onClick={() => setIsUploadModalOpen(true)}
              leftIcon={<UploadCloud className="h-4 w-4 text-indigo-600" />}
            >
              Upload PDF
            </Button>

            <Button
              variant="primary"
              size="sm"
              onClick={() => handleCreateDocument('blank')}
              leftIcon={<Plus className="h-4 w-4" />}
            >
              Create Document
            </Button>

            <div className="h-4 w-px bg-slate-200 mx-1" />

            <div
              className="h-8 w-8 rounded-full bg-indigo-600 text-white flex items-center justify-center font-semibold text-xs border border-white shadow-xs cursor-default"
              title={user?.email || 'User Account'}
            >
              {(user?.displayName?.[0] || user?.email?.[0] || 'U').toUpperCase()}
            </div>
            <button
              onClick={handleSignOut}
              className="p-1.5 rounded-lg text-slate-500 hover:text-rose-600 hover:bg-rose-50 transition-colors"
              title="Sign Out"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </header>

        {/* Scrollable Dashboard View */}
        <main className="flex-1 overflow-y-auto p-8 space-y-10">
          {/* Welcome & Quick Actions Banner */}
          <div className="bg-gradient-to-r from-indigo-900 via-indigo-800 to-slate-900 rounded-2xl p-6 sm:p-8 text-white shadow-md relative overflow-hidden flex flex-col md:flex-row justify-between items-start md:items-center gap-6">
            <div className="max-w-xl space-y-2 z-10">
              <div className="inline-flex items-center gap-2 px-2.5 py-0.5 rounded-full bg-white/10 text-indigo-200 text-xs font-medium backdrop-blur-xs">
                <Sparkles className="h-3.5 w-3.5" />
                <span>Reverse Overleaf Workspace</span>
              </div>
              <h2 className="text-2xl sm:text-3xl font-bold tracking-tight">
                Welcome back to your workspace
              </h2>
              <p className="text-sm text-indigo-200 leading-relaxed">
                Create structured documents visually, view real-time synchronized LaTeX code, or upload existing PDFs to reconstruct and compile.
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-3 z-10">
              <Button
                variant="primary"
                size="md"
                className="bg-white text-indigo-950 hover:bg-slate-100 font-semibold"
                onClick={() => handleCreateDocument('resume')}
                leftIcon={<Plus className="h-4 w-4 text-indigo-600" />}
              >
                Create Document
              </Button>

              <Button
                variant="outline"
                size="md"
                className="border-indigo-400 text-white hover:bg-indigo-800/80"
                onClick={() => setIsUploadModalOpen(true)}
                leftIcon={<UploadCloud className="h-4 w-4 text-indigo-300" />}
              >
                Upload PDF
              </Button>
            </div>
          </div>

          {/* Templates Section */}
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-slate-900">Start with a Template</h3>
                <p className="text-xs text-slate-500">Pick an academic or professional template engineered for LaTeX</p>
              </div>
              <button 
                onClick={() => setActiveTab('templates')}
                className="text-xs font-semibold text-indigo-600 hover:text-indigo-700 flex items-center gap-1"
              >
                View all templates
                <ChevronRight className="h-3.5 w-3.5" />
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
              {TEMPLATES.map((tpl) => (
                <div
                  key={tpl.id}
                  onClick={() => handleCreateDocument(tpl.id)}
                  className="bg-white rounded-xl border border-slate-200/90 p-4 shadow-xs hover:border-indigo-400 hover:shadow-md transition-all cursor-pointer flex flex-col justify-between h-40 group"
                >
                  <div>
                    <div className={`h-7 w-fit px-2 rounded text-[11px] font-semibold flex items-center mb-2.5 ${tpl.thumbnailColor}`}>
                      {tpl.category}
                    </div>
                    <h4 className="font-bold text-sm text-slate-900 group-hover:text-indigo-600 transition-colors line-clamp-1">
                      {tpl.name}
                    </h4>
                    <p className="text-xs text-slate-500 mt-1 line-clamp-2">
                      {tpl.description}
                    </p>
                  </div>

                  <span className="text-[11px] text-indigo-600 font-medium flex items-center gap-1 pt-2 border-t border-slate-100">
                    Use Template <ArrowRight className="h-3 w-3" />
                  </span>
                </div>
              ))}
            </div>
          </section>

          {/* Recent Documents Section */}
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-slate-900">Recent Documents</h3>
                <p className="text-xs text-slate-500">Recently edited papers, resumes, and reports</p>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-xs text-slate-500">{filteredDocuments.length} documents</span>
              </div>
            </div>

            {filteredDocuments.length > 0 ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
                {filteredDocuments.map((doc) => (
                  <DocumentCard
                    key={doc.id}
                    document={doc}
                    onToggleFavorite={handleToggleFavorite}
                  />
                ))}
              </div>
            ) : (
              <div className="rounded-xl border border-dashed border-slate-300 p-12 text-center bg-white">
                <FolderOpen className="h-10 w-10 text-slate-400 mx-auto mb-3" />
                <h4 className="text-sm font-semibold text-slate-800">No documents found</h4>
                <p className="text-xs text-slate-500 mt-1 mb-4">
                  {searchQuery ? 'Try adjusting your search criteria.' : 'Create your first document or start with a template.'}
                </p>
                <Button
                  size="sm"
                  variant="primary"
                  onClick={() => handleCreateDocument('blank')}
                >
                  Create Document
                </Button>
              </div>
            )}
          </section>
        </main>
      </div>

      {/* PDF Upload Modal */}
      <PdfUploadModal
        isOpen={isUploadModalOpen}
        onClose={() => setIsUploadModalOpen(false)}
      />
    </div>
  );
};
