// frontend/pages/safety.tsx
import Head from 'next/head';
import { withAuth } from '../hooks/useAuth';
import DashboardLayout from '../layouts/DashboardLayout';
import SafetyGovernance from '../safety/SafetyGovernance';

function SafetyPage() {
  return (
    <DashboardLayout>
      <Head>
        <title>Safety & Governance - A.O.I.S</title>
      </Head>
      <h2 className="text-3xl font-bold text-blue-400 mb-6">Safety & Governance Interface</h2>
      <p className="text-gray-300 mb-8">Manage safety protocols, review autonomous actions, and ensure secure operation of the A.O.I.S platform.</p>
      <SafetyGovernance />
    </DashboardLayout>
  );
}

export default withAuth(SafetyPage);
