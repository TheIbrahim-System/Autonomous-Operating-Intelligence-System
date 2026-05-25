// frontend/pages/memory.tsx
import Head from 'next/head';
import { withAuth } from '../hooks/useAuth';
import DashboardLayout from '../layouts/DashboardLayout';
import MemoryVisualization from '../memory/MemoryVisualization';

function MemoryPage() {
  return (
    <DashboardLayout>
      <Head>
        <title>Memory Visualization - JARVIS</title>
      </Head>
      <h2 className="text-3xl font-bold text-blue-400 mb-6">Memory Visualization System</h2>
      <p className="text-gray-300 mb-8">Explore JARVIS's short-term, long-term, and semantic memories, their relationships, and contextual retrievals.</p>
      <MemoryVisualization />
    </DashboardLayout>
  );
}

export default withAuth(MemoryPage);
