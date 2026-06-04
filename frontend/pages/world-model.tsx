// frontend/pages/world-model.tsx
import Head from 'next/head';
import { withAuth } from '../hooks/useAuth';
import DashboardLayout from '../layouts/DashboardLayout';
import WorldModelVisualization from '../world_model/WorldModelVisualization';

function WorldModelPage() {
  return (
    <DashboardLayout>
      <Head>
        <title>World Model Visualization - A.O.I.S</title>
      </Head>
      <h2 className="text-3xl font-bold text-blue-400 mb-6">World Model Visualization</h2>
       <p className="text-gray-300 mb-8">Visualize A.O.I.S&apos;s understanding of entities, relationships, environmental state, and predictions.</p>
      <WorldModelVisualization />
    </DashboardLayout>
  );
}

export default withAuth(WorldModelPage);
