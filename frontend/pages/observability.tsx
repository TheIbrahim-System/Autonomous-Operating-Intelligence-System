// frontend/pages/observability.tsx
import Head from 'next/head';
import { withAuth } from '../hooks/useAuth';
import DashboardLayout from '../layouts/DashboardLayout';
import ObservabilityDashboard from '../observability/ObservabilityDashboard';

function ObservabilityPage() {
  return (
    <DashboardLayout>
      <Head>
        <title>Observability - A.O.I.S</title>
      </Head>
      <h2 className="text-3xl font-bold text-blue-400 mb-6">Observability & Diagnostics</h2>
      <p className="text-gray-300 mb-8">Monitor system health, view real-time metrics, traces, and analyze performance across the A.O.I.S platform.</p>
      <ObservabilityDashboard />
    </DashboardLayout>
  );
}

export default withAuth(ObservabilityPage);
