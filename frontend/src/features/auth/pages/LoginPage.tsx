import { useState, useEffect, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { login, clearError } from '../authSlice';
import { Card, CardBody } from '../../../shared/components/ui/Card';
import { Input } from '../../../shared/components/ui/Input';
import { Button } from '../../../shared/components/ui/Button';
import { Alert } from '../../../shared/components/feedback/Alert';
import './LoginPage.css';

export default function LoginPage() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { isAuthenticated, loading, error, requiresTenantSelection, user } =
    useAppSelector((state) => state.auth);

  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [phoneError, setPhoneError] = useState('');

  useEffect(() => {
    if (isAuthenticated) {
      const path = user?.role === 'SUPER_ADMIN' ? '/dashboard' : '/home';
      navigate(path, { replace: true });
    } else if (requiresTenantSelection) {
      navigate('/select-tenant', { replace: true });
    }
  }, [isAuthenticated, requiresTenantSelection, navigate, user]);

  useEffect(() => {
    return () => {
      dispatch(clearError());
    };
  }, [dispatch]);

  function validatePhone(value: string): boolean {
    const cleaned = value.replace(/\s/g, '');
    if (!/^\d{10}$/.test(cleaned)) {
      setPhoneError('Enter a valid 10-digit phone number');
      return false;
    }
    setPhoneError('');
    return true;
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    if (!validatePhone(phone)) return;
    dispatch(login({ phone: phone.replace(/\s/g, ''), password }));
  }

  return (
    <div className="login-page">
      <Card className="login-page__card" padding="lg" shadow="lg">
        <CardBody>
          <div className="login-page__header">
            <div className="login-page__logo">
              <div className="login-page__logo-icon">Rx</div>
              <div className="login-page__logo-text">
                <span>RX</span>Buddy
              </div>
            </div>
            <p className="login-page__subtitle">
              Sign in to manage your pharmacy
            </p>
          </div>

          {error && (
            <Alert
              type="error"
              className="login-page__alert"
              onClose={() => dispatch(clearError())}
            >
              {error}
            </Alert>
          )}

          <form className="login-page__form" onSubmit={handleSubmit}>
            <Input
              label="Phone Number"
              type="tel"
              placeholder="10-digit phone number"
              value={phone}
              onChange={(e) => {
                setPhone(e.target.value);
                if (phoneError) setPhoneError('');
              }}
              error={phoneError}
              fullWidth
              maxLength={10}
              autoComplete="tel"
              required
            />

            <Input
              label="Password"
              type="password"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              fullWidth
              autoComplete="current-password"
              required
            />

            <Button type="submit" fullWidth loading={loading}>
              Sign In
            </Button>
          </form>

          <p className="login-page__footer">
            Don&apos;t have an account?{' '}
            <Link to="/signup">Create one</Link>
          </p>
        </CardBody>
      </Card>
    </div>
  );
}
