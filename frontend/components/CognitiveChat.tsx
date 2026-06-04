// frontend/components/CognitiveChat.tsx
import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useWebSocket } from '../websocket/useWebSocket';
import { useAuth } from '../hooks/useAuth';

interface ChatMessage {
  id: string;
  sender: 'user' | 'ai' | 'system';
  content: string;
  timestamp: string;
  cognitionTrace?: any; // To be defined more strictly later
  memoryRetrievals?: any; // To be defined more strictly later
}

const CognitiveChat: React.FC = () => {
  const { accessToken, user } = useAuth();
  const [input, setInput] = useState('');
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [isTyping, setIsTyping] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  // WebSocket connection for chat and cognitive events
  const { sendMessage, lastMessage, isConnected } = useWebSocket(`/chat?token=${accessToken}`, {
    onOpen: () => console.log('Cognitive Chat WebSocket Connected'),
    onClose: () => console.log('Cognitive Chat WebSocket Disconnected'),
    onError: (event) => console.error('Cognitive Chat WebSocket Error:', event),
  });

  useEffect(() => {
    if (lastMessage) {
      const messageData = JSON.parse(lastMessage.data);
      // Handle different types of messages/events from the backend
      if (messageData.type === 'chat_message') {
        setMessages((prevMessages) => [
          ...prevMessages,
          {
            id: messageData.id,
            sender: messageData.sender,
            content: messageData.content,
            timestamp: new Date().toLocaleTimeString(),
            cognitionTrace: messageData.cognitionTrace,
            memoryRetrievals: messageData.memoryRetrievals,
          },
        ]);
        setIsTyping(false);
      } else if (messageData.type === 'ai_thinking') {
        setIsTyping(true);
      } else if (messageData.type === 'ai_response_start') {
        setIsTyping(true);
        // Optionally, add a placeholder message
      } else if (messageData.type === 'ai_response_chunk') {
        // Append to the last AI message
        setMessages((prevMessages) => {
          const lastMsg = prevMessages[prevMessages.length - 1];
          if (lastMsg && lastMsg.sender === 'ai' && lastMsg.id === messageData.id) {
            return prevMessages.map((msg, index) =>
              index === prevMessages.length - 1
                ? { ...msg, content: msg.content + messageData.content }
                : msg
            );
          } else {
            // New streaming message
            return [
              ...prevMessages,
              {
                id: messageData.id,
                sender: 'ai',
                content: messageData.content,
                timestamp: new Date().toLocaleTimeString(),
              },
            ];
          }
        });
      } else if (messageData.type === 'ai_response_end') {
        setIsTyping(false);
      }
      // Add more handlers for other cognitive events (e.g., agent activity, planning updates)
    }
  }, [lastMessage]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSendMessage = useCallback((e: React.FormEvent) => {
    e.preventDefault();
    if (input.trim() && isConnected && user) {
      const userMessage: ChatMessage = {
        id: `user-${Date.now()}`,
        sender: 'user',
        content: input,
        timestamp: new Date().toLocaleTimeString(),
      };
      setMessages((prevMessages) => [...prevMessages, userMessage]);
      sendMessage(JSON.stringify({ type: 'user_message', content: input, userId: user.id }));
      setInput('');
      setIsTyping(true); // Assume AI will respond
    }
  }, [input, isConnected, sendMessage, user]);

  return (
    <div className="flex flex-col h-[calc(100vh-200px)] bg-gray-800 rounded-lg shadow-lg">
      <div className="flex-1 overflow-y-auto p-4 space-y-4">
        {messages.map((msg) => (
          <div key={msg.id} className={`flex ${msg.sender === 'user' ? 'justify-end' : 'justify-start'}`}>
            <div className={`max-w-xl p-3 rounded-lg ${
              msg.sender === 'user'
                ? 'bg-blue-600 text-white'
                : msg.sender === 'ai'
                  ? 'bg-gray-700 text-white'
                  : 'bg-purple-700 text-white' // System messages
            }`}>
              <div className="font-semibold text-sm mb-1">
                {msg.sender === 'user' ? 'You' : msg.sender === 'ai' ? 'A.O.I.S' : 'System'}
                <span className="ml-2 text-xs text-gray-400">{msg.timestamp}</span>
              </div>
              <p className="text-base whitespace-pre-wrap">{msg.content}</p>
              {msg.cognitionTrace && (
                <div className="mt-2 text-xs text-gray-300 border-t border-gray-600 pt-2">
                  <span className="font-bold">Cognition Trace:</span> {JSON.stringify(msg.cognitionTrace)}
                </div>
              )}
              {msg.memoryRetrievals && (
                <div className="mt-2 text-xs text-gray-300 border-t border-gray-600 pt-2">
                  <span className="font-bold">Memory Retrievals:</span> {JSON.stringify(msg.memoryRetrievals)}
                </div>
              )}
            </div>
          </div>
        ))}
        {isTyping && (
          <div className="flex justify-start">
            <div className="max-w-xl p-3 rounded-lg bg-gray-700 text-white">
              <div className="font-semibold text-sm mb-1">A.O.I.S</div>
              <div className="typing-indicator">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>
        )}
        <div ref={messagesEndRef} />
      </div>

      <form onSubmit={handleSendMessage} className="p-4 border-t border-gray-700 flex items-center">
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder={isConnected ? "Type your message..." : "Connecting to A.O.I.S..."}
          className="flex-1 px-4 py-2 bg-gray-700 border border-gray-600 rounded-lg text-white focus:outline-none focus:ring-2 focus:ring-blue-500"
          disabled={!isConnected || isTyping}
        />
        <button
          type="submit"
          className="ml-4 px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-500 disabled:opacity-50"
          disabled={!isConnected || isTyping || !input.trim()}
        >
          Send
        </button>
      </form>

      <style jsx>{`
        .typing-indicator {
          display: flex;
          align-items: center;
          height: 1em; /* Adjust as needed */
        }
        .typing-indicator span {
          width: 8px;
          height: 8px;
          margin: 0 2px;
          background-color: #fff;
          border-radius: 50%;
          opacity: 0.4;
          animation: bounce 1.4s infinite ease-in-out;
        }
        .typing-indicator span:nth-child(2) {
          animation-delay: 0.2s;
        }
        .typing-indicator span:nth-child(3) {
          animation-delay: 0.4s;
        }
        @keyframes bounce {
          0%, 80%, 100% {
            transform: translateY(0);
            opacity: 0.4;
          }
          40% {
            transform: translateY(-8px);
            opacity: 1;
          }
        }
      `}</style>
    </div>
  );
};

export default CognitiveChat;
