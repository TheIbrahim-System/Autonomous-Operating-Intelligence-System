// frontend/pages/index.tsx
import Head from 'next/head';
import Link from 'next/link';
import { useAuth } from '../hooks/useAuth';

export default function Home() {
  const { isAuthenticated, user, isLoading } = useAuth();

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-900 text-white">
        Loading...
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-gray-900 text-white flex flex-col items-center justify-center">
      <Head>
        <title>A.O.I.S — Autonomous Operating Intelligence System</title>
        <meta name="description" content="The future of AI interaction" />
        <link rel="icon" href="/favicon.ico" />
      </Head>

      <main className="flex flex-col items-center justify-center w-full flex-1 px-20 text-center">
        <h1 className="text-6xl font-bold text-blue-400">
          Welcome to A.O.I.S
        </h1>

        <p className="mt-3 text-2xl">
          Autonomous Operating Intelligence System
        </p>

        <div className="flex flex-wrap items-center justify-around mt-6 sm:w-full md:w-2/3 lg:w-1/2">
          {isAuthenticated ? (
            <>
              <p className="text-xl mb-4">Hello, {user?.username || user?.email}!</p>
              <Link href="/dashboard" className="p-6 mt-6 text-left border rounded-xl hover:text-blue-600 hover:border-blue-600 transition-colors">
                <h3 className="text-2xl font-bold">Go to Dashboard &rarr;</h3>
                <p className="mt-4 text-xl">
                  Access your cognitive interface and agent controls.
                </p>
              </Link>
            </>
          ) : (
            <>
              <Link href="/login" className="p-6 mt-6 text-left border rounded-xl hover:text-blue-600 hover:border-blue-600 transition-colors">
                <h3 className="text-2xl font-bold">Login &rarr;</h3>
                <p className="mt-4 text-xl">
                  Access your existing A.O.I.S account.
                </p>
              </Link>

              <Link href="/register" className="p-6 mt-6 text-left border rounded-xl hover:text-blue-600 hover:border-blue-600 transition-colors">
                <h3 className="text-2xl font-bold">Register &rarr;</h3>
                <p className="mt-4 text-xl">
                  Create a new A.O.I.S account.
                </p>
              </Link>
            </>
          )}
        </div>
      </main>

      <footer className="flex items-center justify-center w-full h-24 border-t border-gray-700">
        <a
          className="flex items-center justify-center"
          href="https://github.com/your-repo" // Replace with actual repo
          target="_blank"
          rel="noopener noreferrer"
        >
          Powered by A.O.I.S
        </a>
      </footer>
    </div>
  );
}
