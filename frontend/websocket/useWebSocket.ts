// frontend/websocket/useWebSocket.ts
import { useEffect, useRef, useState, useCallback } from 'react';
import { WS_BASE_URL } from '../lib/constants';

export interface WebSocketOptions {
  onOpen?: (event: Event) => void;
  onMessage?: (event: MessageEvent) => void;
  onClose?: (event: CloseEvent) => void;
  onError?: (event: Event) => void;
  reconnectInterval?: number; // milliseconds
  reconnectLimit?: number; // number of attempts
}

export const useWebSocket = (path: string, options?: WebSocketOptions) => {
  const [isConnected, setIsConnected] = useState(false);
  const [lastMessage, setLastMessage] = useState<MessageEvent | null>(null);
  const ws = useRef<WebSocket | null>(null);
  const reconnectAttempts = useRef(0);
  const reconnectTimer = useRef<NodeJS.Timeout | null>(null);

  const {
    onOpen,
    onMessage,
    onClose,
    onError,
    reconnectInterval = 3000,
    reconnectLimit = 10,
  } = options || {};

  const connect = useCallback(() => {
    if (ws.current && (ws.current.readyState === WebSocket.OPEN || ws.current.readyState === WebSocket.CONNECTING)) {
      return;
    }

    setIsConnected(false);
    console.log(`Attempting to connect to WebSocket: ${WS_BASE_URL}${path}`);
    ws.current = new WebSocket(`${WS_BASE_URL}${path}`);

    ws.current.onopen = (event) => {
      console.log('WebSocket connected');
      setIsConnected(true);
      reconnectAttempts.current = 0; // Reset reconnect attempts on successful connection
      if (reconnectTimer.current) {
        clearTimeout(reconnectTimer.current);
        reconnectTimer.current = null;
      }
      onOpen?.(event);
    };

    ws.current.onmessage = (event) => {
      setLastMessage(event);
      onMessage?.(event);
    };

    ws.current.onclose = (event) => {
      console.log('WebSocket disconnected', event.code, event.reason);
      setIsConnected(false);
      onClose?.(event);

      if (!event.wasClean && reconnectAttempts.current < reconnectLimit) {
        reconnectAttempts.current++;
        console.log(`Reconnecting in ${reconnectInterval / 1000}s... Attempt ${reconnectAttempts.current}/${reconnectLimit}`);
        reconnectTimer.current = setTimeout(connect, reconnectInterval);
      } else if (reconnectAttempts.current >= reconnectLimit) {
        console.warn('WebSocket reconnect limit reached. Not attempting further reconnections.');
      }
    };

    ws.current.onerror = (event) => {
      console.error('WebSocket error:', event);
      onError?.(event);
      ws.current?.close(); // Close to trigger onclose and potential reconnect
    };
  }, [path, onOpen, onMessage, onClose, onError, reconnectInterval, reconnectLimit]);

  const disconnect = useCallback(() => {
    if (ws.current) {
      console.log('Manually disconnecting WebSocket');
      ws.current.close(1000, 'Client initiated disconnect');
      if (reconnectTimer.current) {
        clearTimeout(reconnectTimer.current);
        reconnectTimer.current = null;
      }
    }
  }, []);

  useEffect(() => {
    connect();

    return () => {
      disconnect();
    };
  }, [connect, disconnect]);

  const sendMessage = useCallback((message: string) => {
    if (ws.current && ws.current.readyState === WebSocket.OPEN) {
      ws.current.send(message);
    } else {
      console.warn('WebSocket is not open. Message not sent:', message);
    }
  }, []);

  return { ws: ws.current, isConnected, lastMessage, sendMessage, connect, disconnect };
};
