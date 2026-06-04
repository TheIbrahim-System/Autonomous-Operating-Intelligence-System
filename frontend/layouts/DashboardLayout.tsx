// frontend/layouts/DashboardLayout.tsx
import React, { ReactNode } from 'react';
import Head from 'next/head';
import Link from 'next/link';
import { useAuth } from '../hooks/useAuth';

interface DashboardLayoutProps {
  children: ReactNode;
  title?: string;
}

const DashboardLayout = ({ children, title = 'A.O.I.S Dashboard' }: DashboardLayoutProps) => {
  const { user, logout, isLoading } = useAuth();

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-900 text-white">
        Loading user data...
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-gray-900 text-white flex flex-col">
      <Head>
        <title>{title}</title>
      </Head>

      <header className="w-full bg-gray-800 p-4 flex justify-between items-center shadow-md">
        <Link href="/dashboard" className="text-2xl font-bold text-blue-400 hover:text-blue-300 transition-colors">
          A.O.I.S
        </Link>
        <nav>
          <ul className="flex space-x-4">
            <li><Link href="/dashboard" className="text-gray-300 hover:text-white">Dashboard</Link></li>
            <li><Link href="/cognitive-chat" className="text-gray-300 hover:text-white">Cognitive Chat</Link></li>
            <li><Link href="/orchestration" className="text-gray-300 hover:text-white">Orchestration</Link></li>
            <li><Link href="/memory" className="text-gray-300 hover:text-white">Memory</Link></li>
            <li><Link href="/world-model" className="text-gray-300 hover:text-white">World Model</Link></li>
            <li><Link href="/observability" className="text-gray-300 hover:text-white">Observability</Link></li>
            <li><Link href="/safety" className="text-gray-300 hover:text-white">Safety</Link></li>
            <li>
              <button
                onClick={logout}
                className="text-red-400 hover:text-red-300 focus:outline-none"
              >
                Logout
              </button>
            </li>
          </ul>
        </nav>
      </header>

      <main className="flex-1 p-8">
        {children}
      </main>

      <footer className="w-full bg-gray-800 p-4 text-center text-gray-500 border-t border-gray-700">
        © {new Date().getFullYear()} A.O.I.S — Autonomous Operating Intelligence System
      </footer>
    </div>
  );
};

export default DashboardLayout;
