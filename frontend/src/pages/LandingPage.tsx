import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { 
  FileText, 
  Code2, 
  Eye, 
  UploadCloud, 
  ArrowRight, 
  Sparkles, 
  Cpu, 
  Layers, 
  Download, 
  Users, 
  Check, 
  Terminal,
  ShieldCheck,
  FileCheck
} from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { PdfUploadModal } from '@/components/upload/PdfUploadModal';
import { TEMPLATES } from '@/constants/templates';

export const LandingPage: React.FC = () => {
  const navigate = useNavigate();
  const [isUploadModalOpen, setIsUploadModalOpen] = useState(false);

  return (
    <div className="min-h-screen bg-white text-slate-900 flex flex-col selection:bg-indigo-100 selection:text-indigo-900">
      {/* Navigation Header */}
      <header className="h-16 border-b border-slate-100 px-6 lg:px-12 flex items-center justify-between sticky top-0 bg-white/90 backdrop-blur-md z-30">
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-indigo-600 text-white flex items-center justify-center font-bold text-lg shadow-sm">
            <span className="font-mono">R</span>
          </div>
          <span className="font-bold text-lg tracking-tight text-slate-950">
            Reverse<span className="text-indigo-600 font-medium">Overleaf</span>
          </span>
          <Badge variant="outline" className="hidden sm:inline-flex text-[11px] font-mono ml-1">
            Part 1 Preview
          </Badge>
        </div>

        <nav className="hidden md:flex items-center gap-8 text-sm font-medium text-slate-600">
          <a href="#how-it-works" className="hover:text-slate-950 transition-colors">How It Works</a>
          <a href="#features" className="hover:text-slate-950 transition-colors">Features</a>
          <a href="#templates" className="hover:text-slate-950 transition-colors">Templates</a>
          <a href="#architecture" className="hover:text-slate-950 transition-colors">AST Architecture</a>
        </nav>

        <div className="flex items-center gap-3">
          <Button
            variant="outline"
            size="sm"
            onClick={() => setIsUploadModalOpen(true)}
            leftIcon={<UploadCloud className="h-4 w-4 text-indigo-600" />}
          >
            Upload PDF
          </Button>

          <Link to="/dashboard">
            <Button variant="primary" size="sm" rightIcon={<ArrowRight className="h-4 w-4" />}>
              Go to Dashboard
            </Button>
          </Link>
        </div>
      </header>

      {/* Hero Section */}
      <section className="pt-20 pb-16 px-6 lg:px-12 max-w-6xl mx-auto text-center">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-indigo-50 border border-indigo-100 text-xs font-medium text-indigo-700 mb-6">
          <Sparkles className="h-3.5 w-3.5" />
          <span>The Next Generation Document Typesetting System</span>
        </div>

        <h1 className="text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight text-slate-950 leading-[1.15] mb-6">
          Write Visually.
          <br />
          <span className="text-indigo-600">Generate LaTeX Automatically.</span>
        </h1>

        <p className="text-lg sm:text-xl text-slate-600 max-w-3xl mx-auto mb-10 leading-relaxed">
          Create and edit documents visually, generate clean LaTeX in real time,
          preview the compiled result, and export to PDF or Word.
        </p>

        {/* Primary & Secondary CTAs */}
        <div className="flex flex-wrap items-center justify-center gap-4 mb-16">
          <Link to="/editor">
            <Button
              variant="primary"
              size="lg"
              className="text-base px-7 h-12 shadow-md hover:shadow-lg transition-all"
              rightIcon={<ArrowRight className="h-5 w-5" />}
            >
              Start Creating
            </Button>
          </Link>

          <Button
            variant="outline"
            size="lg"
            className="text-base px-7 h-12 border-slate-300 hover:border-slate-400 bg-white"
            onClick={() => setIsUploadModalOpen(true)}
            leftIcon={<UploadCloud className="h-5 w-5 text-indigo-600" />}
          >
            Upload PDF
          </Button>
        </div>

        {/* Interactive Product Preview Mock Workspace */}
        <div className="rounded-2xl border border-slate-200/90 bg-slate-900 p-2 sm:p-3 shadow-2xl relative overflow-hidden group">
          <div className="h-7 bg-slate-800/80 rounded-t-xl px-4 flex items-center gap-2 mb-2 border-b border-slate-700/50">
            <div className="flex items-center gap-1.5">
              <div className="h-2.5 w-2.5 rounded-full bg-rose-500/80" />
              <div className="h-2.5 w-2.5 rounded-full bg-amber-500/80" />
              <div className="h-2.5 w-2.5 rounded-full bg-emerald-500/80" />
            </div>
            <span className="text-xs font-mono text-slate-400 mx-auto">
              Reverse Overleaf 3-Panel Workspace (WYSIWYG • LaTeX • PDF)
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-2 text-left h-[380px] bg-slate-950 rounded-lg p-2 overflow-hidden border border-slate-800/60 font-mono text-xs">
            {/* Panel 1 Mock */}
            <div className="bg-slate-900 rounded p-4 border border-slate-800/80 flex flex-col">
              <div className="flex items-center justify-between text-slate-400 border-b border-slate-800 pb-2 mb-3">
                <span className="font-semibold text-slate-200 flex items-center gap-1.5">
                  <FileText className="h-3.5 w-3.5 text-indigo-400" />
                  WYSIWYG Canvas
                </span>
                <span className="text-[10px] bg-slate-800 px-1.5 py-0.5 rounded text-indigo-300">Live</span>
              </div>
              <div className="space-y-2.5 font-sans text-slate-300">
                <div className="h-4 bg-slate-700/50 rounded w-3/4 font-bold text-white text-xs px-1">
                  1. Executive Summary
                </div>
                <div className="h-2.5 bg-slate-800 rounded w-full" />
                <div className="h-2.5 bg-slate-800 rounded w-5/6" />
                <div className="h-2.5 bg-slate-800 rounded w-4/6" />
                <div className="border-l-2 border-indigo-500 pl-2 text-slate-400 italic text-[11px] my-2">
                  "Typesetting without syntax barriers."
                </div>
              </div>
            </div>

            {/* Panel 2 Mock */}
            <div className="bg-zinc-900 rounded p-4 border border-zinc-800 flex flex-col">
              <div className="flex items-center justify-between text-zinc-400 border-b border-zinc-800 pb-2 mb-3">
                <span className="font-semibold text-zinc-200 flex items-center gap-1.5">
                  <Code2 className="h-3.5 w-3.5 text-amber-400" />
                  Monaco LaTeX Editor
                </span>
                <span className="text-[10px] bg-zinc-800 px-1.5 py-0.5 rounded text-amber-300">Auto-Generated</span>
              </div>
              <div className="space-y-1 text-[11px] text-zinc-300">
                <p className="text-blue-400">\documentclass&#123;article&#125;</p>
                <p className="text-zinc-500">% Auto-escaped Canonical AST</p>
                <p className="text-blue-400">\begin&#123;document&#125;</p>
                <p className="text-emerald-400">\section&#123;Executive Summary&#125;</p>
                <p className="text-zinc-400">Typesetting without syntax barriers.</p>
                <p className="text-blue-400">\end&#123;document&#125;</p>
              </div>
            </div>

            {/* Panel 3 Mock */}
            <div className="bg-slate-900 rounded p-4 border border-slate-800/80 flex flex-col">
              <div className="flex items-center justify-between text-slate-400 border-b border-slate-800 pb-2 mb-3">
                <span className="font-semibold text-slate-200 flex items-center gap-1.5">
                  <Eye className="h-3.5 w-3.5 text-emerald-400" />
                  Compiled PDF Preview
                </span>
                <span className="text-[10px] bg-slate-800 px-1.5 py-0.5 rounded text-emerald-300">XeLaTeX</span>
              </div>
              <div className="bg-white rounded p-4 flex-1 shadow-inner text-slate-900 font-serif text-[10px] flex flex-col justify-between">
                <div>
                  <h4 className="font-bold text-xs mb-1 text-center">EXECUTIVE SUMMARY</h4>
                  <p className="text-justify leading-tight text-slate-700">
                    High precision mathematical typesetting and deterministic page geometry rendered through the cloud container sandbox.
                  </p>
                </div>
                <div className="text-[9px] text-center text-slate-400 font-sans border-t border-slate-200 pt-1">
                  Page 1 of 1
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* How It Works Section */}
      <section id="how-it-works" className="py-20 bg-slate-50 border-y border-slate-200/80 px-6 lg:px-12">
        <div className="max-w-6xl mx-auto">
          <div className="text-center max-w-2xl mx-auto mb-16">
            <h2 className="text-xs font-bold uppercase tracking-wider text-indigo-600 mb-2">
              Architecture & Data Flow
            </h2>
            <h3 className="text-3xl font-bold text-slate-950 mb-4">
              Not Simple HTML → LaTeX. A True Canonical AST.
            </h3>
            <p className="text-sm text-slate-600">
              Traditional converters fail because raw HTML loses mathematical semantic constraints and document structure. Reverse Overleaf uses an intermediate structured JSON AST.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
            {[
              {
                step: '01',
                title: 'Visual WYSIWYG',
                desc: 'Write freely on an A4 paper canvas with headings, formatting, and lists.',
                icon: FileText,
              },
              {
                step: '02',
                title: 'Canonical Document AST',
                desc: 'Content serializes in real time into type-safe structured JSON blocks.',
                icon: Layers,
              },
              {
                step: '03',
                title: 'LaTeX Generation',
                desc: 'Generates clean, sanitized LaTeX with proper character escaping and preambles.',
                icon: Code2,
              },
              {
                step: '04',
                title: 'Cloud Compilation',
                desc: 'Compiles into publication-grade PDF displayed directly in your live preview.',
                icon: Eye,
              },
            ].map((item, idx) => (
              <div key={idx} className="bg-white rounded-xl border border-slate-200 p-6 shadow-xs relative">
                <span className="font-mono text-2xl font-bold text-indigo-100 absolute top-4 right-4">
                  {item.step}
                </span>
                <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center mb-4">
                  <item.icon className="h-5 w-5" />
                </div>
                <h4 className="font-bold text-base text-slate-900 mb-2">{item.title}</h4>
                <p className="text-xs text-slate-600 leading-relaxed">{item.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Feature Deep Dive */}
      <section id="features" className="py-20 px-6 lg:px-12 max-w-6xl mx-auto">
        <div className="text-center max-w-2xl mx-auto mb-16">
          <h2 className="text-xs font-bold uppercase tracking-wider text-indigo-600 mb-2">
            Core Capabilities
          </h2>
          <h3 className="text-3xl font-bold text-slate-950">
            Professional Document Engineering
          </h3>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
          <div className="border border-slate-200 rounded-xl p-6 bg-white hover:border-indigo-300 transition-all">
            <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center mb-4">
              <FileCheck className="h-5 w-5" />
            </div>
            <h4 className="font-bold text-lg text-slate-950 mb-2">Rich Editor Workspace</h4>
            <p className="text-sm text-slate-600 leading-relaxed">
              Tiptap-powered page canvas with full heading levels, lists, quotes, dividers, and alignments. Designed for custom semantic nodes like citations and equations.
            </p>
          </div>

          <div className="border border-slate-200 rounded-xl p-6 bg-white hover:border-indigo-300 transition-all">
            <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center mb-4">
              <Terminal className="h-5 w-5" />
            </div>
            <h4 className="font-bold text-lg text-slate-950 mb-2">Live Monaco LaTeX</h4>
            <p className="text-sm text-slate-600 leading-relaxed">
              Real-time synchronized LaTeX code view in VS Code's Monaco editor. Syntax highlighting, line numbers, and instant export to <code className="bg-slate-100 px-1 py-0.5 rounded">.tex</code> source.
            </p>
          </div>

          <div className="border border-slate-200 rounded-xl p-6 bg-white hover:border-indigo-300 transition-all">
            <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center mb-4">
              <Eye className="h-5 w-5" />
            </div>
            <h4 className="font-bold text-lg text-slate-950 mb-2">Live PDF Preview</h4>
            <p className="text-sm text-slate-600 leading-relaxed">
              Built on PDF.js architecture with page navigation, zoom controls, fit-to-width, fit-to-page, and fullscreen presentation modes.
            </p>
          </div>

          <div className="border border-slate-200 rounded-xl p-6 bg-white hover:border-indigo-300 transition-all">
            <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center mb-4">
              <UploadCloud className="h-5 w-5" />
            </div>
            <h4 className="font-bold text-lg text-slate-950 mb-2">PDF to LaTeX Conversion</h4>
            <p className="text-sm text-slate-600 leading-relaxed">
              Upload existing PDFs to extract layout, text blocks, and headings into editable LaTeX AST representations without starting from scratch.
            </p>
          </div>

          <div className="border border-slate-200 rounded-xl p-6 bg-white hover:border-indigo-300 transition-all">
            <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center mb-4">
              <Download className="h-5 w-5" />
            </div>
            <h4 className="font-bold text-lg text-slate-950 mb-2">Multi-Format Export</h4>
            <p className="text-sm text-slate-600 leading-relaxed">
              Export documents at any time to publication-ready PDF, raw LaTeX source code (.tex), or Word DOCX.
            </p>
          </div>

          <div className="border border-slate-200 rounded-xl p-6 bg-white hover:border-indigo-300 transition-all">
            <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center mb-4">
              <Users className="h-5 w-5" />
            </div>
            <h4 className="font-bold text-lg text-slate-950 mb-2">Future Collaboration</h4>
            <p className="text-sm text-slate-600 leading-relaxed">
              Architecture prepared for Firebase real-time sync, multi-user cursors, version history, and cloud document storage.
            </p>
          </div>
        </div>
      </section>

      {/* Templates Section */}
      <section id="templates" className="py-20 bg-slate-50 border-t border-slate-200 px-6 lg:px-12">
        <div className="max-w-6xl mx-auto">
          <div className="text-center max-w-2xl mx-auto mb-16">
            <h2 className="text-xs font-bold uppercase tracking-wider text-indigo-600 mb-2">
              Curated Templates
            </h2>
            <h3 className="text-3xl font-bold text-slate-950 mb-4">
              Start with Structured Precision
            </h3>
            <p className="text-sm text-slate-600">
              Choose from standard academic, career, and technical templates engineered for immaculate LaTeX compilation.
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {TEMPLATES.map((tpl) => (
              <div
                key={tpl.id}
                onClick={() => navigate('/editor')}
                className="bg-white rounded-xl border border-slate-200 p-5 shadow-xs hover:border-indigo-400 hover:shadow-md transition-all cursor-pointer flex flex-col justify-between"
              >
                <div>
                  <div className={`h-8 w-fit px-3 rounded text-xs font-semibold flex items-center mb-3 ${tpl.thumbnailColor}`}>
                    {tpl.category}
                  </div>
                  <h4 className="font-bold text-base text-slate-900 mb-1">{tpl.name}</h4>
                  <p className="text-xs text-slate-600 line-clamp-2">{tpl.description}</p>
                </div>

                <div className="pt-4 border-t border-slate-100 flex items-center justify-between text-xs text-indigo-600 font-medium">
                  <span>Open in Editor</span>
                  <ArrowRight className="h-3.5 w-3.5" />
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Bottom CTA Banner */}
      <section className="py-20 px-6 lg:px-12 bg-indigo-900 text-white text-center">
        <div className="max-w-3xl mx-auto space-y-6">
          <h2 className="text-3xl sm:text-4xl font-extrabold tracking-tight">
            Ready to experience the Reverse Overleaf workflow?
          </h2>
          <p className="text-indigo-200 text-base">
            No steep LaTeX learning curve. No tedious boilerplate. Write visually and get deterministic TeX code instantaneously.
          </p>
          <div className="pt-4 flex flex-wrap items-center justify-center gap-4">
            <Link to="/editor">
              <Button
                variant="primary"
                size="lg"
                className="bg-white text-indigo-950 hover:bg-slate-100"
                rightIcon={<ArrowRight className="h-4 w-4" />}
              >
                Open Editor Workspace
              </Button>
            </Link>
            <Link to="/dashboard">
              <Button
                variant="outline"
                size="lg"
                className="border-indigo-400 text-white hover:bg-indigo-800"
              >
                Explore Dashboard
              </Button>
            </Link>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="h-16 border-t border-slate-200 bg-white px-6 lg:px-12 flex items-center justify-between text-xs text-slate-500">
        <div>
          Reverse Overleaf &copy; 2026. Production Grade Architecture (Part 1).
        </div>
        <div className="flex items-center gap-6">
          <Link to="/dashboard" className="hover:text-slate-900">Dashboard</Link>
          <Link to="/editor" className="hover:text-slate-900">Editor</Link>
          <a href="https://github.com" target="_blank" rel="noreferrer" className="hover:text-slate-900">GitHub</a>
        </div>
      </footer>

      {/* PDF Upload Modal */}
      <PdfUploadModal
        isOpen={isUploadModalOpen}
        onClose={() => setIsUploadModalOpen(false)}
      />
    </div>
  );
};
