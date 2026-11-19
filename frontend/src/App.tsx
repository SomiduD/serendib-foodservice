import { AuthProvider, useAuth } from './context/AuthContext';
import { AdminPortal } from './pages/AdminPortal';
import { AuthPage } from './pages/AuthPage';
import { RestaurantPortal } from './pages/RestaurantPortal';
import { WarehousePortal } from './pages/WarehousePortal';

function AppShell() {
  const { user, loading, logout } = useAuth();

  if (loading) {
    return (
      <div className="container" style={{ textAlign: 'center', paddingTop: '4rem' }}>
        Loading Serendib Foodservice...
      </div>
    );
  }

  if (!user) {
    return <AuthPage />;
  }

  return (
    <div>
      <header className="topbar">
        <div className="brand">
          <div>
            Serendib Foodservice
            <span className="brand-sub">Sri Lankan B2B Hospitality Supply</span>
          </div>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.85rem' }}>
          <div style={{ textAlign: 'right', fontSize: '0.85rem' }}>
            <div style={{ fontWeight: 600 }}>
              {user.restaurantName ?? user.fullName}
            </div>
            <div style={{ opacity: 0.85, fontSize: '0.76rem' }}>
              {user.role.replace('_', ' ')} · {user.email}
            </div>
          </div>
          <button className="btn btn-secondary btn-sm" onClick={logout}>
            Sign Out
          </button>
        </div>
      </header>

      {user.role === 'RESTAURANT' && <RestaurantPortal />}
      {user.role === 'WAREHOUSE_STAFF' && <WarehousePortal />}
      {user.role === 'ADMIN' && <AdminPortal />}
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppShell />
    </AuthProvider>
  );
}
