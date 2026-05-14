import { useEffect } from 'react';
import './Toast.css';

type ToastType = 'info' | 'success' | 'warning' | 'error';

interface ToastProps {
  type?: ToastType;
  message: string;
  onClose: () => void;
  duration?: number;
}

export function Toast({ type = 'info', message, onClose, duration = 3000 }: ToastProps) {
  useEffect(() => {
    const timer = setTimeout(onClose, duration);
    return () => clearTimeout(timer);
  }, [onClose, duration]);

  const classes = ['toast', `toast--${type}`].join(' ');

  return (
    <div className={classes} role="alert">
      <span className="toast__message">{message}</span>
      <button className="toast__close" onClick={onClose} aria-label="Dismiss">
        &times;
      </button>
    </div>
  );
}
