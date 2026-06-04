// frontend/pages/orchestration.tsx
import Head from 'next/head';
import { withAuth } from '../hooks/useAuth';
import DashboardLayout from '../layouts/DashboardLayout';
import MultiAgentOrchestrationDashboard from '../orchestration/MultiAgentOrchestrationDashboard';

function OrchestrationPage() {
  return (
    <DashboardLayout>
      <Head>
        <title>Orchestration - A.O.I.S</title>
      </Head>
      <h2 className="text-3xl font-bold text-blue-400 mb-6">Multi-Agent Orchestration Dashboard</h2>
      <p className="text-gray-300 mb-8">Monitor and manage multi-agent workflows, task delegation, and distributed coordination in real-time.</p>
      <MultiAgentOrchestrationDashboard />
    </DashboardLayout>
  );
}

export default withAuth(OrchestrationPage);
