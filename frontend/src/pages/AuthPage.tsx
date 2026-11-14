import { useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';

const DEMO_ACCOUNTS = [
  { label: 'Restaurant (Colombo)', email: 'chef@gallefacekitchen.lk' },
  { label: 'Restaurant 2 (Colombo)', email: 'orders@dutchhospitalseafood.lk' },
  { label: 'Warehouse Staff (CMB-01)', email: 'colombo.staff@serendib.lk' },
  { label: 'Operations Admin', email: 'admin@serendib.lk' },
];

export function AuthPage() {
  const { login, registerRestaurant } = useAuth();
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [email, setEmail] = useState('chef@gallefacekitchen.lk');
  const [password, setPassword] = useState('Password@123');
  const [fullName, setFullName] = useState('');
  const [restaurantName, setRestaurantName] = useState('');
  const [restaurantCity, setRestaurantCity] = useState('Colombo');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      if (mode === 'login') {
        await login(email, password);
      } else {
        await registerRestaurant({ email, password, fullName, restaurantName, restaurantCity });
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to authenticate. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-wrapper">
      <div className="auth-card">
        <div style={{ marginBottom: '1.25rem' }}>
          <h1 style={{ margin: 0, fontSize: '1.5rem', color: '#0f5c43' }}>Serendib Foodservice</h1>
          <p className="muted" style={{ margin: '0.25rem 0 0' }}>
            Sri Lankan B2B Restaurant Supply & FEFO Inventory Platform
          </p>
        </div>

        <div className="tabs">
          <button
            type="button"
            className={`tab ${mode === 'login' ? 'active' : ''}`}
            onClick={() => {
              setMode('login');
              setError(null);
            }}
          >
            Sign In
          </button>
          <button
            type="button"
            className={`tab ${mode === 'register' ? 'active' : ''}`}
            onClick={() => {
              setMode('register');
              setError(null);
            }}
          >
            Register Restaurant
          </button>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit} className="stack">
          {mode === 'register' && (
            <>
              <div>
                <label className="muted">Contact Full Name</label>
                <input
                  className="input"
                  required
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="e.g. Saman Wijesekera"
                />
              </div>
              <div>
                <label className="muted">Restaurant / Hotel Name</label>
                <input
                  className="input"
                  required
                  value={restaurantName}
                  onChange={(e) => setRestaurantName(e.target.value)}
                  placeholder="e.g. Upali's by Nawaloka"
                />
              </div>
              <div>
                <label className="muted">City</label>
                <input
                  className="input"
                  required
                  value={restaurantCity}
                  onChange={(e) => setRestaurantCity(e.target.value)}
                  placeholder="Colombo / Kandy / Galle"
                />
              </div>
            </>
          )}

          <div>
            <label className="muted">Work Email</label>
            <input
              className="input"
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>

          <div>
            <label className="muted">Password</label>
            <input
              className="input"
              type="password"
              required
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>

          <button className="btn btn-primary" type="submit" disabled={submitting}>
            {submitting ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Restaurant Account'}
          </button>
        </form>

        {mode === 'login' && (
          <div style={{ marginTop: '1.25rem', paddingTop: '1rem', borderTop: '1px solid #dde3e0' }}>
            <div className="muted" style={{ fontWeight: 600 }}>
              Quick-Fill Demo Accounts (Password: Password@123)
            </div>
            <div className="demo-grid">
              {DEMO_ACCOUNTS.map((acc) => (
                <button
                  key={acc.email}
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setEmail(acc.email);
                    setPassword('Password@123');
                  }}
                >
                  {acc.label}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
