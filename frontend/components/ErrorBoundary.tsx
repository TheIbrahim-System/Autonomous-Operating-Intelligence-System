// frontend/components/ErrorBoundary.tsx
import React, { Component, ErrorInfo, ReactNode } from 'react';

interface Props {
  children?: ReactNode;
  fallback?: ReactNode;
}

interface State {
  hasError: boolean;
  error?: Error;
}

class ErrorBoundary extends Component<Props, State> {
  public state: State = {
    hasError: false,
    error: undefined,
  };

  public static getDerivedStateFromError(error: Error): State {
    // Update state so the next render will show the fallback UI.
    return { hasError: true, error };
  }

  public componentDidCatch(error: Error, errorInfo: ErrorInfo) {
    console.error("Uncaught error:", error, errorInfo);
    // You can also log the error to an error reporting service here
    // logErrorToMyService(error, errorInfo);
  }

  public render() {
    if (this.state.hasError) {
      if (this.props.fallback) {
        return this.props.fallback;
      }
      return (
        <div className="min-h-screen flex flex-col items-center justify-center bg-red-900 text-white p-4">
          <h1 className="text-4xl font-bold mb-4">Oops! Something went wrong.</h1>
           <p className="text-lg mb-4">We&apos;re sorry, but an unexpected error occurred.</p>
          {this.state.error && (
            <div className="bg-red-800 p-4 rounded-md text-sm text-red-200 max-w-lg overflow-auto">
              <p className="font-semibold">Error Message:</p>
              <pre className="whitespace-pre-wrap">{this.state.error.message}</pre>
              {/* <p className="font-semibold mt-2">Stack Trace:</p>
              <pre className="whitespace-pre-wrap">{this.state.error.stack}</pre> */}
            </div>
          )}
          <button
            onClick={() => window.location.reload()}
            className="mt-6 px-6 py-3 bg-blue-600 text-white rounded-md hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-500"
          >
            Reload Page
          </button>
        </div>
      );
    }

    return this.props.children;
  }
}

export default ErrorBoundary;
