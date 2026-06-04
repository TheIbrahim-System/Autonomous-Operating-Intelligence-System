// frontend/pages/unauthorized.tsx
import Head from 'next/head';
import Link from 'next/link';

export default function Unauthorized() {
  return (
    <div className="min-h-screen flex flex-col items-center justify-center bg-gray-900 text-white">
      <Head>
        <title>Unauthorized - A.O.I.S</title>
      </Head>

      <div className="text-center p-8 bg-gray-800 rounded-lg shadow-lg">
        <h1 className="text-5xl font-bold text-red-500 mb-4">403</h1>
        <h2 className="text-3xl font-semibold text-gray-200 mb-6">Access Denied</h2>
        <p className="text-lg text-gray-400 mb-8">
          You do not have the necessary permissions to view this page.
        </p>
        <Link href="/dashboard" className="px-6 py-3 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors duration-300">
          Go to Dashboard
        </Link>
        <p className="mt-4 text-sm text-gray-500">
          If you believe this is an error, please contact support.
        </p>
      </div>
    </div>
  );
}
