// frontend/pages/dashboard.tsx
import Head from 'next/head';
import { useAuth, withAuth } from '../hooks/useAuth';
import Link from 'next/link';

function Dashboard() {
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
        <title>Dashboard - A.O.I.S</title>
      </Head>

      <header className="w-full bg-gray-800 p-4 flex justify-between items-center shadow-md">
        <h1 className="text-2xl font-bold text-blue-400">A.O.I.S Dashboard</h1>
        <nav>
          <ul className="flex space-x-4">
            <li><Link href="/dashboard" className="text-gray-300 hover:text-white">Dashboard</Link></li>
            <li><Link href="/cognitive-chat" className="text-gray-300 hover:text-white">Cognitive Chat</Link></li>
            <li><Link href="/orchestration" className="text-gray-300 hover:text-white">Orchestration</Link></li>
            <li><Link href="/memory" className="text-gray-300 hover:text-white">Memory</Link></li>
            <li><Link href="/observability" className="text-gray-300 hover:text-white">Observability</Link></li>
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
        <h2 className="text-4xl font-bold mb-6">Welcome, {user?.username || user?.email}!</h2>
        <p className="text-lg text-gray-300 mb-8">
          This is your central hub for interacting with the A.O.I.S — Autonomous Operating Intelligence System.
        </p>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          <Link href="/cognitive-chat" className="block bg-gray-800 p-6 rounded-lg shadow-lg hover:shadow-xl transition-shadow duration-300">
            <h3 className="text-xl font-semibold text-blue-400 mb-2">Cognitive Chat</h3>
            <p className="text-gray-400">Engage with A.O.I.S, see real-time cognition, and trace reasoning steps.</p>
          </Link>

          <Link href="/orchestration" className="block bg-gray-800 p-6 rounded-lg shadow-lg hover:shadow-xl transition-shadow duration-300">
            <h3 className="text-xl font-semibold text-blue-400 mb-2">Agent Orchestration</h3>
            <p className="text-gray-400">Monitor and manage multi-agent workflows and task delegation.</p>
          </Link>

          <Link href="/memory" className="block bg-gray-800 p-6 rounded-lg shadow-lg hover:shadow-xl transition-shadow duration-300">
            <h3 className="text-xl font-semibold text-blue-400 mb-2">Memory Visualization</h3>
             <p className="text-gray-400">Explore A.O.I.S&apos;s short-term, long-term, and semantic memories.</p>
          </Link>

          <Link href="/world-model" className="block bg-gray-800 p-6 rounded-lg shadow-lg hover:shadow-xl transition-shadow duration-300">
            <h3 className="text-xl font-semibold text-blue-400 mb-2">World Model</h3>
             <p className="text-gray-400">Visualize A.O.I.S&apos;s understanding of the environment and entities.</p>
          </Link>

          <Link href="/observability" className="block bg-gray-800 p-6 rounded-lg shadow-lg hover:shadow-xl transition-shadow duration-300">
            <h3 className="text-xl font-semibold text-blue-400 mb-2">Observability</h3>
            <p className="text-gray-400">Access system health, logs, traces, and performance metrics.</p>
          </Link>

          <Link href="/safety" className="block bg-gray-800 p-6 rounded-lg shadow-lg hover:shadow-xl transition-shadow duration-300">
            <h3 className="text-xl font-semibold text-blue-400 mb-2">Safety & Governance</h3>
            <p className="text-gray-400">Manage safety protocols, permissions, and emergency controls.</p>
          </Link>
        </div>
      </main>

      <footer className="w-full bg-gray-800 p-4 text-center text-gray-500 border-t border-gray-700">
        © {new Date().getFullYear()} A.O.I.S — Autonomous Operating Intelligence System
      </footer>
    </div>
  );
}

export default withAuth(Dashboard);
