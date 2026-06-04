// frontend/pages/cognitive-chat.tsx
import Head from 'next/head';
import { withAuth } from '../hooks/useAuth';
import CognitiveChat from '../components/CognitiveChat';
import DashboardLayout from '../layouts/DashboardLayout'; // Assuming a layout component

function CognitiveChatPage() {
  return (
    <DashboardLayout>
      <Head>
        <title>Cognitive Chat - A.O.I.S</title>
      </Head>
      <h2 className="text-3xl font-bold text-blue-400 mb-6">Cognitive Chat Interface</h2>
      <p className="text-gray-300 mb-8">Engage with A.O.I.S, observe real-time cognition, and trace reasoning steps.</p>
      <CognitiveChat />
    </DashboardLayout>
  );
}

export default withAuth(CognitiveChatPage);
