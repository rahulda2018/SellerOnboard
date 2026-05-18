import StatusBadge from './StatusBadge';

export default function SellersTable({
  sellers,
  selected,
  onToggleSelect,
  onToggleSelectAll,
  onUpdateStatus,
}) {
  const allSelected = sellers.length > 0 && selected.size === sellers.length;

  if (!sellers.length) {
    return <p className="empty">No seller requests yet. Run the agent to submit one.</p>;
  }

  return (
    <div className="table-wrapper">
      <table>
        <thead>
          <tr>
            <th>
              <input
                type="checkbox"
                checked={allSelected}
                onChange={onToggleSelectAll}
                title="Select all"
              />
            </th>
            <th>#</th>
            <th>First Name</th>
            <th>Last Name</th>
            <th>Email</th>
            <th>Phone</th>
            <th>Business Name</th>
            <th>Status</th>
            <th>Submitted</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {sellers.map((seller, idx) => (
            <tr key={seller.id} className={selected.has(seller.id) ? 'row-selected' : ''}>
              <td>
                <input
                  type="checkbox"
                  checked={selected.has(seller.id)}
                  onChange={() => onToggleSelect(seller.id)}
                />
              </td>
              <td>{idx + 1}</td>
              <td>{seller.firstName}</td>
              <td>{seller.lastName}</td>
              <td>{seller.email}</td>
              <td>{seller.phone}</td>
              <td>{seller.businessName}</td>
              <td><StatusBadge status={seller.status} /></td>
              <td>{new Date(seller.createdAt).toLocaleString()}</td>
              <td className="actions">
                <button
                  className="btn btn-approve"
                  disabled={seller.status === 'approved'}
                  onClick={() => onUpdateStatus(seller.id, 'approved')}
                >
                  Grant
                </button>
                <button
                  className="btn btn-reject"
                  disabled={seller.status === 'rejected'}
                  onClick={() => onUpdateStatus(seller.id, 'rejected')}
                >
                  Reject
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
