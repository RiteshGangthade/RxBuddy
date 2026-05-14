import { type ReactNode } from 'react';
import './Alert.css';

type AlertType = 'info' | 'success' | 'warning' | 'error';

interface AlertProps {
  type?: AlertType;
  children: ReactNode;
  onClose?: () => void;
  className?: string;
}

export function Alert({ type = 'info', children, onClose, className = '' }: AlertProps) {
  const classes = ['alert', `alert--${type}`, className].filter(Boolean).join(' ');

  return (
    <div className={classes} role="alert">
      <div className="alert__content">{children}</div>
      {onClose && (
        <button className="alert__close" onClick={onClose} aria-label="Dismiss">
          &times;
        </button>
      )}
    </div>
  );
}
