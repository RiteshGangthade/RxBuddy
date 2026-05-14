import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Card, CardHeader, CardBody, Button, Input } from '../../../shared/components/ui';
import { Alert } from '../../../shared/components/feedback';
import { formatCurrency } from '../../../shared/utils/formatters';
import { useCreateReturnMutation } from '../returnApi';
import './ReturnFormPage.css';

interface BillDetail {
  id: number;
  billNumber: string;
  items: BillItem[];
}

interface BillItem {
  productId: number;
  productName: string;
  quantity: number;
  unitPrice: number;
}

interface ReturnItemRow {
  productId: number;
  productName: string;
  maxQuantity: number;
  unitPrice: number;
  quantity: string;
  reason: string;
  restock: boolean;
}

export default function ReturnFormPage() {
  const navigate = useNavigate();

  const [billNumber, setBillNumber] = useState('');
  const [billDetail, setBillDetail] = useState<BillDetail | null>(null);
  const [returnItems, setReturnItems] = useState<ReturnItemRow[]>([]);
  const [notes, setNotes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [lookupLoading, setLookupLoading] = useState(false);

  const [createReturn, { isLoading: creating }] = useCreateReturnMutation();

  const handleLookupBill = async () => {
    if (!billNumber.trim()) return;
    setError(null);
    setLookupLoading(true);

    try {
      const response = await fetch(
        `/api/v1/bills/number/${encodeURIComponent(billNumber.trim())}`,
        {
          headers: {
            Authorization: `Bearer ${localStorage.getItem('access_token') ?? ''}`,
          },
        }
      );
      const result = await response.json();
      if (result.success && result.data) {
        const bill = result.data as BillDetail;
        setBillDetail(bill);
        setReturnItems(
          bill.items.map((item) => ({
            productId: item.productId,
            productName: item.productName,
            maxQuantity: item.quantity,
            unitPrice: item.unitPrice,
            quantity: '',
            reason: '',
            restock: true,
          }))
        );
      } else {
        setError('Bill not found.');
        setBillDetail(null);
        setReturnItems([]);
      }
    } catch {
      setError('Failed to look up bill.');
    } finally {
      setLookupLoading(false);
    }
  };

  const updateItem = (index: number, field: keyof ReturnItemRow, value: string | boolean) => {
    setReturnItems((prev) =>
      prev.map((item, i) => (i === index ? { ...item, [field]: value } : item))
    );
  };

  const total = returnItems.reduce((sum, item) => {
    const qty = Number(item.quantity) || 0;
    return sum + qty * item.unitPrice;
  }, 0);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!billDetail) {
      setError('Please look up a bill first.');
      return;
    }

    const items = returnItems
      .filter((item) => Number(item.quantity) > 0)
      .map((item) => ({
        productId: item.productId,
        quantity: Number(item.quantity),
        reason: item.reason || 'Customer return',
        restock: item.restock,
      }));

    if (items.length === 0) {
      setError('Add at least one item with quantity > 0.');
      return;
    }

    try {
      await createReturn({
        billId: billDetail.id,
        items,
        notes: notes.trim() || undefined,
      }).unwrap();
      navigate('/returns');
    } catch (err) {
      const message =
        err && typeof err === 'object' && 'data' in err
          ? ((err as { data?: { message?: string } }).data?.message ?? 'Operation failed.')
          : 'Failed to create return.';
      setError(message);
    }
  };

  return (
    <div className="return-form">
      <div className="return-form__header">
        <Button variant="ghost" onClick={() => navigate('/returns')}>
          &larr; Back to Returns
        </Button>
        <h1 className="return-form__title">Create Return</h1>
      </div>

      {error && <Alert type="error" onClose={() => setError(null)}>{error}</Alert>}

      <form onSubmit={handleSubmit} className="return-form__form">
        <Card>
          <CardHeader>
            <h2 className="return-form__section-title">Bill Lookup</h2>
          </CardHeader>
          <CardBody>
            <div className="return-form__lookup-row">
              <Input
                label="Bill Number"
                value={billNumber}
                onChange={(e) => setBillNumber(e.target.value)}
                placeholder="Enter bill number..."
                fullWidth
              />
              <Button
                variant="primary"
                type="button"
                onClick={handleLookupBill}
                loading={lookupLoading}
              >
                Look Up
              </Button>
            </div>
            {billDetail && (
              <p className="return-form__bill-info">
                Bill: <strong>{billDetail.billNumber}</strong> &mdash; {billDetail.items.length} item(s)
              </p>
            )}
          </CardBody>
        </Card>

        {returnItems.length > 0 && (
          <Card>
            <CardHeader>
              <h2 className="return-form__section-title">Return Items</h2>
            </CardHeader>
            <CardBody>
              <div className="return-form__items">
                {returnItems.map((item, index) => (
                  <div key={item.productId} className="return-form__item-row">
                    <div className="return-form__item-info">
                      <span className="return-form__item-name">{item.productName}</span>
                      <span className="return-form__item-meta">
                        {formatCurrency(item.unitPrice)} x max {item.maxQuantity}
                      </span>
                    </div>
                    <Input
                      label="Qty"
                      type="number"
                      min="0"
                      max={String(item.maxQuantity)}
                      value={item.quantity}
                      onChange={(e) => updateItem(index, 'quantity', e.target.value)}
                    />
                    <Input
                      label="Reason"
                      value={item.reason}
                      onChange={(e) => updateItem(index, 'reason', e.target.value)}
                      placeholder="Reason for return"
                    />
                    <label className="return-form__restock-label">
                      <input
                        type="checkbox"
                        checked={item.restock}
                        onChange={(e) => updateItem(index, 'restock', e.target.checked)}
                      />
                      Restock
                    </label>
                  </div>
                ))}
              </div>

              <div className="return-form__total">
                <strong>Refund Total: {formatCurrency(total)}</strong>
              </div>
            </CardBody>
          </Card>
        )}

        <Card>
          <CardBody>
            <div className="return-form__notes-group">
              <label className="return-form__label">Notes</label>
              <textarea
                className="return-form__textarea"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                rows={3}
                placeholder="Additional notes..."
              />
            </div>
          </CardBody>
        </Card>

        <div className="return-form__actions">
          <Button variant="outline" type="button" onClick={() => navigate('/returns')}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" loading={creating} disabled={!billDetail}>
            Submit Return
          </Button>
        </div>
      </form>
    </div>
  );
}
