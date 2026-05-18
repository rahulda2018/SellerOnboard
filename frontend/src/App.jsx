import { useEffect, useState, useCallback } from 'react';
import SellersTable from './components/SellersTable';
import BulkActionBar from './components/BulkActionBar';

const API = '/api/sellers';

export default function App() {
  const [sellers, setSellers] = useState([]);
  const [selected, setSelected] = useState(new Set());
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchSellers = useCallback(async () => {
    try {
      const res = await fetch(API);
      if (!res.ok) throw new Error('Failed to fetch');
      setSellers(await res.json());
      setError(null);
    } catch {
      setError('Unable to reach backend. Is it running on :4000?');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchSellers();
    const interval = setInterval(fetchSellers, 10000);
    return () => clearInterval(interval);
  }, [fetchSellers]);

  async function updateStatus(id, status) {
    await fetch(`${API}/${id}/status`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status }),
    });
    fetchSellers();
  }

  async function bulkUpdate(status) {
    if (!selected.size) return;
    await fetch(`${API}/bulk`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ ids: [...selected], status }),
    });
    setSelected(new Set());
    fetchSellers();
  }

  function toggleSelect(id) {
    setSelected((prev) => {
      const next = new Set(prev);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });
  }

  function toggleSelectAll() {
    if (selected.size === sellers.length) {
      setSelected(new Set());
    } else {
      setSelected(new Set(sellers.map((s) => s.id)));
    }
  }

  return (
    <div className="app">
      <header className="app-header">
        <h1>Seller Onboarding — Admin</h1>
        <span className="subtitle">
          {sellers.length} request{sellers.length !== 1 ? 's' : ''}
        </span>
      </header>

      {error && <div className="error-banner">{error}</div>}

      {selected.size > 0 && (
        <BulkActionBar
          count={selected.size}
          onApprove={() => bulkUpdate('approved')}
          onReject={() => bulkUpdate('rejected')}
          onClear={() => setSelected(new Set())}
        />
      )}

      {loading ? (
        <p className="loading">Loading...</p>
      ) : (
        <SellersTable
          sellers={sellers}
          selected={selected}
          onToggleSelect={toggleSelect}
          onToggleSelectAll={toggleSelectAll}
          onUpdateStatus={updateStatus}
        />
      )}
    </div>
  );
}
