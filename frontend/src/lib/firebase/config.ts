// Firebase Configuration & Service Abstraction Interfaces

export interface FirebaseConfigOptions {
  apiKey?: string;
  authDomain?: string;
  projectId?: string;
  storageBucket?: string;
  messagingSenderId?: string;
  appId?: string;
}

export const firebaseConfig: FirebaseConfigOptions = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
};

// Abstract Storage Contract for Client
export interface IFileStorageService {
  uploadFile(file: File, path: string): Promise<string>;
  downloadFile(path: string): Promise<Blob>;
  getFileUrl(path: string): Promise<string>;
  deleteFile(path: string): Promise<void>;
}

// Abstract Auth Contract for Client
export interface IAuthService {
  getCurrentUser(): Promise<{ uid: string; email: string | null; displayName: string | null } | null>;
  signInWithGoogle(): Promise<void>;
  signOut(): Promise<void>;
}

// Development / Fallback storage implementation
export class MockFileStorageService implements IFileStorageService {
  async uploadFile(file: File, path: string): Promise<string> {
    return URL.createObjectURL(file);
  }

  async downloadFile(path: string): Promise<Blob> {
    return new Blob(['Mock file content'], { type: 'application/pdf' });
  }

  async getFileUrl(path: string): Promise<string> {
    return path;
  }

  async deleteFile(path: string): Promise<void> {
    // No-op
  }
}

export const fileStorageService: IFileStorageService = new MockFileStorageService();
