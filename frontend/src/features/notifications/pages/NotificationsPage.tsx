import { useState } from 'react';
import { Card, CardBody, Button, Badge } from '../../../shared/components/ui';
import { Pagination } from '../../../shared/components/data-display';
import { Spinner, Alert } from '../../../shared/components/feedback';
import { formatDateTime } from '../../../shared/utils/formatters';
import {
  useGetNotificationsQuery,
  useMarkAsReadMutation,
  useMarkAllAsReadMutation,
  type Notification,
} from '../notificationApi';
import './NotificationsPage.css';

const PAGE_SIZE = 20;

export default function NotificationsPage() {
  const [page, setPage] = useState(0);

  const { data: response, isLoading, error } = useGetNotificationsQuery({ page, size: PAGE_SIZE });
  const [markAsRead] = useMarkAsReadMutation();
  const [markAllAsRead, { isLoading: markingAll }] = useMarkAllAsReadMutation();

  const notifications = response?.data?.content ?? [];
  const totalPages = response?.data?.totalPages ?? 0;

  const handleMarkRead = async (id: number) => {
    try {
      await markAsRead(id).unwrap();
    } catch {
      /* silent */
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllAsRead().unwrap();
    } catch {
      /* silent */
    }
  };

  const typeVariant = (type: string): 'default' | 'primary' | 'success' | 'warning' | 'danger' => {
    switch (type) {
      case 'LOW_STOCK': return 'warning';
      case 'EXPIRY_ALERT': return 'danger';
      case 'PAYMENT_DUE': return 'warning';
      case 'SUBSCRIPTION': return 'primary';
      case 'SYSTEM': return 'default';
      default: return 'default';
    }
  };

  if (isLoading) {
    return (
      <div className="notifications-page__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="notifications-page">
      <div className="notifications-page__header">
        <h1 className="notifications-page__title">Notifications</h1>
        <Button variant="outline" onClick={handleMarkAllRead} loading={markingAll}>
          Mark All as Read
        </Button>
      </div>

      {error && <Alert type="error">Failed to load notifications.</Alert>}

      <div className="notifications-page__list">
        {notifications.length === 0 ? (
          <Card>
            <CardBody>
              <p className="notifications-page__empty">No notifications.</p>
            </CardBody>
          </Card>
        ) : (
          notifications.map((n: Notification) => (
            <Card
              key={n.id}
              className={`notifications-page__item ${!n.read ? 'notifications-page__item--unread' : ''}`}
            >
              <CardBody>
                <div
                  className="notifications-page__item-content"
                  onClick={() => !n.read && handleMarkRead(n.id)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => e.key === 'Enter' && !n.read && handleMarkRead(n.id)}
                >
                  <div className="notifications-page__item-top">
                    <Badge variant={typeVariant(n.type)}>
                      {n.type.replace(/_/g, ' ')}
                    </Badge>
                    <span className="notifications-page__item-time">
                      {formatDateTime(n.createdAt)}
                    </span>
                  </div>
                  <h3 className="notifications-page__item-title">{n.title}</h3>
                  <p className="notifications-page__item-message">{n.message}</p>
                  {!n.read && (
                    <span className="notifications-page__unread-dot" />
                  )}
                </div>
              </CardBody>
            </Card>
          ))
        )}
      </div>

      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
    </div>
  );
}
