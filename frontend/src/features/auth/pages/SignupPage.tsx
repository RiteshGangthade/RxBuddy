import { useState, useEffect, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import { signup, clearError } from '../authSlice';
import { Card, CardBody } from '../../../shared/components/ui/Card';
import { Input } from '../../../shared/components/ui/Input';
import { Button } from '../../../shared/components/ui/Button';
import { Alert } from '../../../shared/components/feedback/Alert';
import './SignupPage.css';

const PLANS = [
  {
    id: 'free',
    name: 'Free',
    price: '0',
    period: 'forever',
    features: ['1 user', '50 products', '100 customers', 'Basic billing'],
  },
  {
    id: 'basic',
    name: 'Basic',
    price: '499',
    period: '/month',
    features: ['3 users', '500 products', '1,000 customers', 'GST invoicing'],
  },
  {
    id: 'pro',
    name: 'Pro',
    price: '999',
    period: '/month',
    features: [
      '10 users',
      '5,000 products',
      '10,000 customers',
      'Doctor commissions',
      'Loyalty program',
    ],
  },
  {
    id: 'enterprise',
    name: 'Enterprise',
    price: '2,499',
    period: '/month',
    features: [
      'Unlimited users',
      'Unlimited products',
      'Unlimited customers',
      'Multi-store',
      'Priority support',
    ],
  },
];

interface FormErrors {
  name?: string;
  phone?: string;
  password?: string;
  storeName?: string;
}

export default function SignupPage() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { isAuthenticated, loading, error } = useAppSelector(
    (state) => state.auth
  );

  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [storeName, setStoreName] = useState('');
  const [selectedPlan, setSelectedPlan] = useState('free');
  const [formErrors, setFormErrors] = useState<FormErrors>({});

  useEffect(() => {
    if (isAuthenticated) {
      navigate('/home', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  useEffect(() => {
    return () => {
      dispatch(clearError());
    };
  }, [dispatch]);

  function validate(): boolean {
    const errors: FormErrors = {};

    if (!name.trim()) errors.name = 'Name is required';
    if (!/^\d{10}$/.test(phone.replace(/\s/g, '')))
      errors.phone = 'Enter a valid 10-digit phone number';
    if (password.length < 6)
      errors.password = 'Password must be at least 6 characters';
    if (!storeName.trim()) errors.storeName = 'Store name is required';

    setFormErrors(errors);
    return Object.keys(errors).length === 0;
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    if (!validate()) return;

    dispatch(
      signup({
        name: name.trim(),
        phone: phone.replace(/\s/g, ''),
        email: email.trim() || undefined,
        password,
        storeName: storeName.trim(),
        planCode: selectedPlan.toUpperCase(),
      })
    );
  }

  return (
    <div className="signup-page">
      <Card className="signup-page__card" padding="lg" shadow="lg">
        <CardBody>
          <div className="signup-page__header">
            <div className="signup-page__logo">
              <div className="signup-page__logo-icon">Rx</div>
              <div className="signup-page__logo-text">
                <span>RX</span>Buddy
              </div>
            </div>
            <p className="signup-page__subtitle">
              Create your pharmacy account
            </p>
          </div>

          {error && (
            <Alert
              type="error"
              className="signup-page__alert"
              onClose={() => dispatch(clearError())}
            >
              {error}
            </Alert>
          )}

          <form className="signup-page__form" onSubmit={handleSubmit}>
            <p className="signup-page__section-title">Account Details</p>

            <div className="signup-page__row">
              <Input
                label="Full Name"
                placeholder="Your name"
                value={name}
                onChange={(e) => {
                  setName(e.target.value);
                  if (formErrors.name)
                    setFormErrors((p) => ({ ...p, name: undefined }));
                }}
                error={formErrors.name}
                fullWidth
                required
              />
              <Input
                label="Phone Number"
                type="tel"
                placeholder="10-digit number"
                value={phone}
                onChange={(e) => {
                  setPhone(e.target.value);
                  if (formErrors.phone)
                    setFormErrors((p) => ({ ...p, phone: undefined }));
                }}
                error={formErrors.phone}
                fullWidth
                maxLength={10}
                required
              />
            </div>

            <div className="signup-page__row">
              <Input
                label="Email (Optional)"
                type="email"
                placeholder="you@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                fullWidth
              />
              <Input
                label="Password"
                type="password"
                placeholder="Min 6 characters"
                value={password}
                onChange={(e) => {
                  setPassword(e.target.value);
                  if (formErrors.password)
                    setFormErrors((p) => ({ ...p, password: undefined }));
                }}
                error={formErrors.password}
                fullWidth
                required
              />
            </div>

            <p className="signup-page__section-title">Store Information</p>

            <Input
              label="Store / Pharmacy Name"
              placeholder="e.g. MedPlus Pharmacy"
              value={storeName}
              onChange={(e) => {
                setStoreName(e.target.value);
                if (formErrors.storeName)
                  setFormErrors((p) => ({ ...p, storeName: undefined }));
              }}
              error={formErrors.storeName}
              fullWidth
              required
            />

            <p className="signup-page__section-title">Choose a Plan</p>

            <div className="signup-page__plans">
              {PLANS.map((plan) => (
                <div
                  key={plan.id}
                  className={`signup-page__plan-card${
                    selectedPlan === plan.id
                      ? ' signup-page__plan-card--selected'
                      : ''
                  }`}
                  onClick={() => setSelectedPlan(plan.id)}
                  role="radio"
                  aria-checked={selectedPlan === plan.id}
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      setSelectedPlan(plan.id);
                    }
                  }}
                >
                  <div className="signup-page__plan-name">{plan.name}</div>
                  <div className="signup-page__plan-price">
                    {plan.price === '0' ? (
                      'Free'
                    ) : (
                      <>
                        &#8377;{plan.price}
                        <span>{plan.period}</span>
                      </>
                    )}
                  </div>
                  <ul className="signup-page__plan-features">
                    {plan.features.map((f) => (
                      <li key={f}>{f}</li>
                    ))}
                  </ul>
                </div>
              ))}
            </div>

            <Button type="submit" fullWidth loading={loading}>
              Create Account
            </Button>
          </form>

          <p className="signup-page__footer">
            Already have an account?{' '}
            <Link to="/login">Sign in</Link>
          </p>
        </CardBody>
      </Card>
    </div>
  );
}
