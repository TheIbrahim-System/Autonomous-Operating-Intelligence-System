// frontend/websocket/EventBusContext.tsx
import React, { createContext, useContext, useEffect, useRef, useCallback, ReactNode } from 'react';
import { useWebSocket } from './useWebSocket';
import { useAuth } from '../hooks/useAuth';
import { AppEvent, WebSocketMessage } from '../types/events';

// Define the EventBus context type
interface EventBusContextType {
  subscribe: (eventType: string, callback: (event: AppEvent) => void) => () => void;
  publish: (event: AppEvent) => void; // For internal use or if frontend needs to publish
  isConnected: boolean;
}

const EventBusContext = createContext<EventBusContextType | undefined>(undefined);

interface EventStreamProviderProps {
  children: ReactNode;
}

export const EventStreamProvider = ({ children }: EventStreamProviderProps) => {
  const { accessToken, isAuthenticated } = useAuth();
  const subscribers = useRef(new Map<string, Set<(event: AppEvent) => void>>());
  const wsConnections = useRef<{ [key: string]: ReturnType<typeof useWebSocket> }>({});

  // Define the WebSocket paths for different event streams
  const eventStreamPaths = useMemo(() => ([
    '/events/global', // General events, or a multiplexed stream
    '/events/cognition',
    '/events/memory',
    '/events/orchestration',
    '/events/world-model',
    '/events/observability',
    '/events/safety',
    // Add other specific event streams as needed
  ]), []);

  // Central message handler for all WebSockets
  const handleIncomingMessage = useCallback((event: MessageEvent) => {
    try {
      const wsMessage: WebSocketMessage = JSON.parse(event.data);
      const appEvent: AppEvent = wsMessage.event;

      if (appEvent && appEvent.type) {
        // Publish to specific event type subscribers
        subscribers.current.get(appEvent.type)?.forEach(callback => callback(appEvent));
        // Publish to 'all' event type subscribers (if any)
        subscribers.current.get('ALL_EVENTS')?.forEach(callback => callback(appEvent));
      }
    } catch (error) {
      console.error('Error parsing WebSocket message:', error);
    }
  }, []);

  // Initialize and manage WebSocket connections
  useEffect(() => {
    if (!isAuthenticated || !accessToken) {
      // Disconnect all if not authenticated
      Object.values(wsConnections.current).forEach(conn => conn.disconnect());
      wsConnections.current = {};
      return;
    }

    eventStreamPaths.forEach(path => {
      if (!wsConnections.current[path]) {
        // Create a new WebSocket connection for each path
        wsConnections.current[path] = useWebSocket(`${path}?token=${accessToken}`, {
          onMessage: handleIncomingMessage,
          onOpen: () => console.log(`EventStream: ${path} Connected`),
          onClose: () => console.log(`EventStream: ${path} Disconnected`),
          onError: (e) => console.error(`EventStream: ${path} Error:`, e),
        });
      } else {
        // If already exists, ensure it's connected and update token if necessary
        // (This part is tricky with `useWebSocket` hook, might need to re-evaluate if token changes often)
        // For simplicity, `useWebSocket` handles reconnects, but token changes might require a full re-init
      }
    });

    // Cleanup function to disconnect all WebSockets
    return () => {
      Object.values(wsConnections.current).forEach(conn => conn.disconnect());
      wsConnections.current = {};
    };
  }, [isAuthenticated, accessToken, eventStreamPaths, handleIncomingMessage]);

  // Check overall connection status
  const isAnyWsConnected = Object.values(wsConnections.current).some(conn => conn.isConnected);

  const subscribe = useCallback((eventType: string, callback: (event: AppEvent) => void) => {
    if (!subscribers.current.has(eventType)) {
      subscribers.current.set(eventType, new Set());
    }
    subscribers.current.get(eventType)?.add(callback);

    return () => {
      subscribers.current.get(eventType)?.delete(callback);
      if (subscribers.current.get(eventType)?.size === 0) {
        subscribers.current.delete(eventType);
      }
    };
  }, []);

  const publish = useCallback((event: AppEvent) => {
    subscribers.current.get(event.type)?.forEach(callback => callback(event));
    subscribers.current.get('ALL_EVENTS')?.forEach(callback => callback(event));
  }, []);

  const value = {
    subscribe,
    publish,
    isConnected: isAnyWsConnected,
  };

  return <EventBusContext.Provider value={value}>{children}</EventBusContext.Provider>;
};

export const useEventBus = () => {
  const context = useContext(EventBusContext);
  if (context === undefined) {
    throw new Error('useEventBus must be used within an EventStreamProvider');
  }
  return context;
};
