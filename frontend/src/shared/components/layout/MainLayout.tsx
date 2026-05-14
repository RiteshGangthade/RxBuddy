import { Outlet, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { logout } from '../../../features/auth/authSlice';
import { useIdleTimeout } from '../../hooks/useIdleTimeout';
import { Header } from './Header';
import { Sidebar } from './Sidebar';
import './MainLayout.css';

export function MainLayout() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { sidebarCollapsed } = useAppSelector((state) => state.ui);

  useIdleTimeout({
    timeout: 15 * 60 * 1000,
    onTimeout: () => {
      dispatch(logout());
      navigate('/login', { replace: true });
    },
  });

  const layoutClasses = [
    'main-layout',
    sidebarCollapsed ? 'main-layout--collapsed' : '',
  ]
    .filter(Boolean)
    .join(' ');

  return (
    <div className={layoutClasses}>
      <Sidebar />
      <div className="main-layout__content-wrapper">
        <Header />
        <main className="main-layout__main">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
