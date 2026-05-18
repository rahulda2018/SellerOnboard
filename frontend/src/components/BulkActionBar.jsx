export default function BulkActionBar({ count, onApprove, onReject, onClear }) {
  return (
    <div className="bulk-bar">
      <span>{count} selected</span>
      <button className="btn btn-approve" onClick={onApprove}>Grant Selected</button>
      <button className="btn btn-reject" onClick={onReject}>Reject Selected</button>
      <button className="btn btn-clear" onClick={onClear}>Clear</button>
    </div>
  );
}
