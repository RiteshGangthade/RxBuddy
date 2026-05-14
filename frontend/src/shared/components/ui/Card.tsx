import { type ReactNode } from 'react';
import './Card.css';

interface CardProps {
  children: ReactNode;
  className?: string;
  padding?: 'sm' | 'md' | 'lg';
  shadow?: 'sm' | 'md' | 'lg';
}

export function Card({ children, className = '', padding = 'md', shadow = 'sm' }: CardProps) {
  const classes = ['card', `card--padding-${padding}`, `card--shadow-${shadow}`, className]
    .filter(Boolean)
    .join(' ');
  return <div className={classes}>{children}</div>;
}

interface CardSectionProps {
  children: ReactNode;
  className?: string;
}

export function CardHeader({ children, className = '' }: CardSectionProps) {
  return <div className={`card__header ${className}`.trim()}>{children}</div>;
}

export function CardBody({ children, className = '' }: CardSectionProps) {
  return <div className={`card__body ${className}`.trim()}>{children}</div>;
}

export function CardFooter({ children, className = '' }: CardSectionProps) {
  return <div className={`card__footer ${className}`.trim()}>{children}</div>;
}
