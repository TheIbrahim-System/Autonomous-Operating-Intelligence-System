// frontend/websocket/EventBusContext.tsx
import React, { createContext, useContext, useEffect, useRef, useCallback, useMemo, ReactNode } from 'react';
import { useAuth } from '../hooks/useAuth';
import { AppEvent, WebSocketMessage } from '../types/events';
import { WS_BASE_URL } from '../lib/constants';

// Define the EventBus context type
interface EventBusContextType {
  subscribe: (eventType: string, callback: (event: AppEvent) => void) => () => void;
  publish: (event: AppEvent) => void; // For internal use or if frontend needs to publish
  isConnected: boolean;
}

const EventBusContext = createContext<EventBusContextType | undefined>(undefined);

interface WebSocketConnectionManager {
  ws: WebSocket | null;
  isConnected: boolean;
  reconnectAttempts: number;
  reconnectTimer: NodeJS.Timeout | null;
}

interface EventStreamProviderProps {
  children: ReactNode;
}

/**
 * EventStreamProvider manages multiple WebSocket connections for event streaming.
 *
 * ARCHITECTURE NOTE:
 * We avoid violating React's Rules of Hooks by:
 * 1. Managing WebSocket instances directly in refs (not calling hooks in loops)
 * 2. Using useEffect to safely initialize and manage connections
 * 3. Properly cleaning up resources on unmount and auth state changes
 */
export const EventStreamProvider = ({ children }: EventStreamProviderProps) => {
  const { accessToken, isAuthenticated } = useAuth();
  const subscribers = useRef(new Map<string, Set<(event: AppEvent) => void>>());

  // Store WebSocket connection managers
  const wsConnections = useRef<{ [key: string]: WebSocketConnectionManager }>({});

  // Track which connections exist to prevent duplicate creation
  const connectionPaths = useRef<Set<string>>(new Set());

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

  /**
   * Create a WebSocket connection for a specific path
   * This function is called from useEffect (complies with Rules of Hooks)
   */
  const createWebSocketConnection = useCallback((path: string, token: string) => {
    if (wsConnections.current[path]) {
      return; // Connection already exists
    }

    const url = `${WS_BASE_URL}${path}?token=${token}`;
    console.log(`Creating WebSocket connection to: ${url}`);

    const connectionManager: WebSocketConnectionManager = {
      ws: null,
      isConnected: false,
      reconnectAttempts: 0,
      reconnectTimer: null,
    };

    const reconnectLimit = 10;
    const reconnectInterval = 3000;

    const connect = () => {
      if (connectionManager.ws &&
          (connectionManager.ws.readyState === WebSocket.OPEN ||
           connectionManager.ws.readyState === WebSocket.CONNECTING)) {
        return;
      }

      connectionManager.ws = new WebSocket(url);

      connectionManager.ws.onopen = () => {
        console.log(`EventStream: ${path} Connected`);
        connectionManager.isConnected = true;
        connectionManager.reconnectAttempts = 0;
        if (connectionManager.reconnectTimer) {
          clearTimeout(connectionManager.reconnectTimer);
          connectionManager.reconnectTimer = null;
        }
      };

      connectionManager.ws.onmessage = (event: MessageEvent) => {
        handleIncomingMessage(event);
      };

      connectionManager.ws.onclose = () => {
        console.log(`EventStream: ${path} Disconnected`);
        connectionManager.isConnected = false;

        if (connectionManager.reconnectAttempts < reconnectLimit) {
          connectionManager.reconnectAttempts++;
          console.log(`Reconnecting to ${path} in ${reconnectInterval / 1000}s... Attempt ${connectionManager.reconnectAttempts}/${reconnectLimit}`);
          connectionManager.reconnectTimer = setTimeout(connect, reconnectInterval);
        } else if (connectionManager.reconnectAttempts >= reconnectLimit) {
          console.warn(`WebSocket reconnect limit reached for ${path}. Not attempting further reconnections.`);
        }
      };

      connectionManager.ws.onerror = (event: Event) => {
        console.error(`EventStream: ${path} Error:`, event);
        connectionManager.ws?.close(); // Close to trigger onclose and potential reconnect
      };
    };

    connect();
    wsConnections.current[path] = connectionManager;
  }, [handleIncomingMessage]);

  /**
   * Disconnect a WebSocket connection
   */
  const disconnectWebSocket = useCallback((path: string) => {
    const connection = wsConnections.current[path];
    if (connection) {
      if (connection.reconnectTimer) {
        clearTimeout(connection.reconnectTimer);
        connection.reconnectTimer = null;
      }
      if (connection.ws) {
        connection.ws.close(1000, 'Client initiated disconnect');
        connection.ws = null;
      }
      delete wsConnections.current[path];
      connectionPaths.current.delete(path);
    }
  }, []);

  // Initialize and manage WebSocket connections
  useEffect(() => {
    if (!isAuthenticated || !accessToken) {
      // Disconnect all if not authenticated
      connectionPaths.current.forEach(path => {
        disconnectWebSocket(path);
      });
      connectionPaths.current.clear();
      return;
    }

    // Initialize all paths
    eventStreamPaths.forEach(path => {
      if (!connectionPaths.current.has(path)) {
        connectionPaths.current.add(path);
        createWebSocketConnection(path, accessToken);
      }
    });

    // Cleanup function to disconnect all WebSockets
    return () => {
      connectionPaths.current.forEach(path => {
        disconnectWebSocket(path);
      });
    };
  }, [isAuthenticated, accessToken, eventStreamPaths, createWebSocketConnection, disconnectWebSocket]);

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

