// frontend/pages/_app.tsx
import React from 'react';
import { AppProps } from 'next/app';
import { AuthProvider } from '../hooks/useAuth';
import { EventStreamProvider } from '../websocket/EventBusContext';
import '../styles/globals.css';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import ErrorBoundary from '../components/ErrorBoundary'; // Import ErrorBoundary

const queryClient = new QueryClient();

function MyApp({ Component, pageProps }: AppProps) {
  return (
    <QueryClientProvider client={queryClient}>
      <ErrorBoundary> {/* Wrap the entire application with ErrorBoundary */}
        <AuthProvider>
          <EventStreamProvider>
            <Component {...pageProps} />
          </EventStreamProvider>
        </AuthProvider>
      </ErrorBoundary>
    </QueryClientProvider>
  );
}

export default MyApp;
