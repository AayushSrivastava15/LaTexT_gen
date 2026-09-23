import React from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/Button';
import { Home, ArrowLeft } from 'lucide-react';

export const NotFoundPage: React.FC = () => {
  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 px-6">
      <div className="max-w-md w-full text-center space-y-6">
        <div className="font-mono text-7xl font-extrabold text-indigo-600">404</div>
        <h1 className="text-2xl font-bold text-slate-900">Page not found</h1>
        <p className="text-sm text-slate-600">
          The document or workspace view you requested does not exist or has been relocated.
        </p>
        <div className="flex justify-center gap-3">
          <Link to="/dashboard">
            <Button variant="primary" leftIcon={<Home className="h-4 w-4" />}>
              Dashboard
            </Button>
          </Link>
          <Link to="/">
            <Button variant="outline" leftIcon={<ArrowLeft className="h-4 w-4" />}>
              Back to Home
            </Button>
          </Link>
        </div>
      </div>
    </div>
  );
};
