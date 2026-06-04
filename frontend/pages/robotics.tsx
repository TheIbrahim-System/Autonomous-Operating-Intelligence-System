// frontend/pages/robotics.tsx
import Head from 'next/head';
import { withAuth } from '../hooks/useAuth';
import DashboardLayout from '../layouts/DashboardLayout';
import RoboticsControlPanel from '../robotics/RoboticsControlPanel';

function RoboticsPage() {
  return (
    <DashboardLayout>
      <Head>
        <title>Robotics Control - A.O.I.S</title>
      </Head>
      <h2 className="text-3xl font-bold text-blue-400 mb-6">Robotics & Embodied Control</h2>
       <p className="text-gray-300 mb-8">Monitor and control A.O.I.S&apos;s embodied agents, view sensor data, and manage robotic operations.</p>
      <RoboticsControlPanel />
    </DashboardLayout>
  );
}

export default withAuth(RoboticsPage);
