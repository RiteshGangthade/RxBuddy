import { useState, useCallback, useRef, useEffect, useMemo } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Card, CardBody, CardHeader, Button, Input, Badge } from '../../../shared/components/ui';
import { Alert } from '../../../shared/components/feedback';
import { formatCurrency } from '../../../shared/utils/formatters';
import { API_BASE_URL } from '../../../shared/utils/constants';
import { getAccessToken } from '../../../shared/utils/storage';
import { useCreateBillMutation, useAddPaymentMutation, useCancelBillMutation, useGetBillByIdQuery, useLazyGetCustomerRecentBillsQuery, type CreateBillItemRequest, type Bill } from '../billingApi';
import { useLazySearchProductsQuery, type Product } from '../../catalog/products/productApi';
import { useLazyGetCustomersQuery, useCreateCustomerMutation, type Customer } from '../../customers/customerApi';
import { useGetActiveDoctorsQuery, type Doctor } from '../../doctors/doctorApi';
import { useGetDiscountConfigsQuery, type DiscountConfig } from '../../settings/settingsApi';
import './POSPage.css';

/* ── Types ── */

interface CartItem {
  productId: number;
  productName: string;
  categoryId: number | null;
  quantity: number;
  unitPrice: number;
  discountPercent: number;
  taxPercent: number;
  maxStock: number;
}

interface PaymentRow {
  mode: string;
  amount: string;
  referenceNumber: string;
}

const PAYMENT_MODES = [
  { value: 'CASH', label: 'Cash' },
  { value: 'CARD', label: 'Card' },
  { value: 'UPI', label: 'UPI' },
  { value: 'CREDIT', label: 'Credit' },
];

/* ── Component ── */

export default function POSPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const draftId = searchParams.get('draft');
  const searchRef = useRef<HTMLInputElement>(null);

  // Draft loading
  const { data: draftBillRes } = useGetBillByIdQuery(Number(draftId), { skip: !draftId });
  const [cancelBill] = useCancelBillMutation();
  const draftLoaded = useRef(false);

  // Product search
  const [searchTerm, setSearchTerm] = useState('');
  const [searchResults, setSearchResults] = useState<Product[]>([]);
  const [showResults, setShowResults] = useState(false);
  const [triggerSearch] = useLazySearchProductsQuery();

  // Customer search + inline create fields
  const [customerSearch, setCustomerSearch] = useState('');
  const [customerResults, setCustomerResults] = useState<Customer[]>([]);
  const [showCustomerResults, setShowCustomerResults] = useState(false);
  const [selectedCustomer, setSelectedCustomer] = useState<Customer | null>(null);
  const [triggerCustomerSearch] = useLazyGetCustomersQuery();
  const [createCustomer] = useCreateCustomerMutation();

  // Inline new customer fields (always visible below search)
  const [newName, setNewName] = useState('');
  const [newPhone, setNewPhone] = useState('');
  const [newCity, setNewCity] = useState('');
  const nameManuallyEdited = useRef(false);

  // Customer purchase history
  const [triggerRecentBills, { data: recentBillsRes }] = useLazyGetCustomerRecentBillsQuery();
  const recentBills: Bill[] = recentBillsRes?.data ?? [];

  // Past due
  const [includePastDue, setIncludePastDue] = useState(false);

  // Discount configs (loaded once for auto-apply)
  const { data: discountConfigsRes } = useGetDiscountConfigsQuery();
  const discountConfigs: DiscountConfig[] = discountConfigsRes?.data ?? [];

  const getAutoDiscount = useCallback((productId: number, categoryId: number | null): number => {
    // Priority: Product > Category > Default
    const prodConfig = discountConfigs.find(c => c.configType === 'PRODUCT_WISE' && c.productId === productId);
    if (prodConfig) return prodConfig.discountPercentage;
    if (categoryId) {
      const catConfig = discountConfigs.find(c => c.configType === 'CATEGORY_WISE' && c.categoryId === categoryId);
      if (catConfig) return catConfig.discountPercentage;
    }
    const defaultConfig = discountConfigs.find(c => c.configType === 'FLAT');
    return defaultConfig?.discountPercentage ?? 0;
  }, [discountConfigs]);

  // Doctor
  const { data: activeDoctorsRes } = useGetActiveDoctorsQuery();
  const activeDoctors: Doctor[] = activeDoctorsRes?.data ?? [];
  const [doctorSearch, setDoctorSearch] = useState('');
  const [showDoctorResults, setShowDoctorResults] = useState(false);
  const [selectedDoctor, setSelectedDoctor] = useState<Doctor | null>(null);
  const filteredDoctors = doctorSearch.trim().length >= 1
    ? activeDoctors.filter(d => d.name.toLowerCase().includes(doctorSearch.toLowerCase()))
    : [];

  // Cart
  const [cart, setCart] = useState<CartItem[]>([]);

  // Discount
  const [discountPercent, setDiscountPercent] = useState('0');

  // Payments
  const [payments, setPayments] = useState<PaymentRow[]>([
    { mode: 'CASH', amount: '', referenceNumber: '' },
  ]);

  // State
  const [createBill, { isLoading: creating }] = useCreateBillMutation();
  const [addPayment] = useAddPaymentMutation();
  const [error, setError] = useState<string | null>(null);
  const [successBill, setSuccessBill] = useState<{ id: number; billNumber: string } | null>(null);

  // Track if bill was submitted (to skip auto-save on success)
  const billSubmitted = useRef(false);

  // Refs for auto-save on unmount (refs always reflect latest state)
  const cartRef = useRef(cart);
  const selectedCustomerRef = useRef(selectedCustomer);
  const selectedDoctorRef = useRef(selectedDoctor);
  const discountPercentRef = useRef(discountPercent);
  useEffect(() => { cartRef.current = cart; }, [cart]);
  useEffect(() => { selectedCustomerRef.current = selectedCustomer; }, [selectedCustomer]);
  useEffect(() => { selectedDoctorRef.current = selectedDoctor; }, [selectedDoctor]);
  useEffect(() => { discountPercentRef.current = discountPercent; }, [discountPercent]);

  // Auto-save draft on unmount (navigating away)
  useEffect(() => {
    return () => {
      // Don't auto-save if: bill was submitted, cart is empty, or already creating
      if (billSubmitted.current || cartRef.current.length === 0) return;

      const token = getAccessToken();
      if (!token) return;

      const items = cartRef.current.map((i) => ({
        productId: i.productId, quantity: i.quantity, unitPrice: i.unitPrice,
        discountPercentage: 0, taxPercentage: i.taxPercent,
      }));

      const body = JSON.stringify({
        customerId: selectedCustomerRef.current?.id ?? null,
        doctorId: selectedDoctorRef.current?.id ?? null,
        discountPercentage: Number(discountPercentRef.current) || 0,
        items,
        payments: [],
        isDraft: true,
      });

      const headers = { 'Content-Type': 'application/json', 'Authorization': `Bearer ${token}` };

      // If resuming from a draft, cancel old draft before saving new one
      if (draftId) {
        fetch(`${API_BASE_URL}/v1/bills/${draftId}/cancel`, {
          method: 'POST', headers, keepalive: true,
        }).catch(() => {});
      }

      // Fire-and-forget with keepalive so it survives page navigation
      fetch(`${API_BASE_URL}/v1/bills`, {
        method: 'POST', headers, body, keepalive: true,
      }).catch(() => { /* best effort */ });
    };
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Debounced searches
  const searchTimeout = useRef<ReturnType<typeof setTimeout>>(undefined);
  const customerSearchTimeout = useRef<ReturnType<typeof setTimeout>>(undefined);

  // Derived: unpaid/partial bills for past due calculation
  const unpaidBills = useMemo(() => {
    return recentBills.filter(b => (b.status === 'PARTIAL' || b.status === 'UNPAID') && (b.balanceAmount ?? 0) > 0);
  }, [recentBills]);

  const pastDueAmount = useMemo(() => {
    return unpaidBills.reduce((sum, b) => sum + (b.balanceAmount ?? 0), 0);
  }, [unpaidBills]);

  // Derived: last bought products (unique, from all recent bills, max 10)
  const lastBoughtProducts = useMemo(() => {
    const seen = new Set<number>();
    const products: { productId: number; productName: string; unitPrice: number; quantity: number }[] = [];
    for (const bill of recentBills) {
      if (!bill.items) continue;
      for (const item of bill.items) {
        if (!seen.has(item.productId) && products.length < 10) {
          seen.add(item.productId);
          products.push({
            productId: item.productId,
            productName: item.productName,
            unitPrice: item.unitPrice,
            quantity: item.quantity,
          });
        }
      }
    }
    return products;
  }, [recentBills]);

  const handleSearchChange = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const value = e.target.value;
      setSearchTerm(value);
      if (searchTimeout.current) clearTimeout(searchTimeout.current);
      if (value.trim().length < 2) { setSearchResults([]); setShowResults(false); return; }
      searchTimeout.current = setTimeout(async () => {
        try {
          const result = await triggerSearch(value.trim()).unwrap();
          setSearchResults(result?.data?.content ?? []);
          setShowResults(true);
        } catch { setSearchResults([]); }
      }, 300);
    },
    [triggerSearch]
  );

  const handleCustomerSearch = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const value = e.target.value;
      setCustomerSearch(value);
      // Auto-fill name field from search text only if user hasn't manually edited it
      if (!nameManuallyEdited.current) {
        setNewName(value);
      }
      if (customerSearchTimeout.current) clearTimeout(customerSearchTimeout.current);
      if (value.trim().length < 2) { setCustomerResults([]); setShowCustomerResults(false); return; }
      customerSearchTimeout.current = setTimeout(async () => {
        try {
          const result = await triggerCustomerSearch({ page: 0, size: 10, search: value.trim() }).unwrap();
          setCustomerResults(result?.data?.content ?? []);
          setShowCustomerResults(true);
        } catch { setCustomerResults([]); }
      }, 300);
    },
    [triggerCustomerSearch]
  );

  const selectCustomer = (customer: Customer) => {
    setSelectedCustomer(customer);
    setCustomerSearch('');
    setShowCustomerResults(false);
    setNewName(''); setNewPhone(''); setNewCity('');
    setIncludePastDue(false);
    triggerRecentBills(customer.id);
  };

  const clearCustomer = () => {
    setSelectedCustomer(null);
    setCustomerSearch('');
    setNewName(''); setNewPhone(''); setNewCity('');
    setIncludePastDue(false);
    nameManuallyEdited.current = false;
  };

  const selectDoctor = (doctor: Doctor) => {
    setSelectedDoctor(doctor);
    setDoctorSearch('');
    setShowDoctorResults(false);
  };

  const clearDoctor = () => { setSelectedDoctor(null); setDoctorSearch(''); };

  useEffect(() => {
    return () => {
      if (searchTimeout.current) clearTimeout(searchTimeout.current);
      if (customerSearchTimeout.current) clearTimeout(customerSearchTimeout.current);
    };
  }, []);

  // Load draft bill data into POS state
  useEffect(() => {
    const draftBill = draftBillRes?.data;
    if (!draftBill || draftLoaded.current) return;
    if (draftBill.status !== 'DRAFT') return;
    draftLoaded.current = true;

    // Populate cart from draft items
    if (draftBill.items?.length) {
      setCart(draftBill.items.map((item) => ({
        productId: item.productId,
        productName: item.productName,
        categoryId: null,
        quantity: item.quantity,
        unitPrice: item.unitPrice,
        discountPercent: item.discountPercentage ?? 0,
        taxPercent: item.taxPercentage ?? 0,
        maxStock: 9999,
      })));
    }

    // Populate discount
    if (draftBill.discountPercentage > 0) {
      setDiscountPercent(String(draftBill.discountPercentage));
    }

    // Populate customer (as minimal object for display)
    if (draftBill.customerId) {
      setSelectedCustomer({
        id: draftBill.customerId,
        name: draftBill.customerName ?? 'Customer',
        phone: draftBill.customerPhone ?? '',
        email: null, addressLine: null, city: null, state: null, pincode: null,
        dob: null, gender: null, customerType: 'REGULAR', allergies: null, notes: null,
        active: true, walletBalance: 0, createdAt: '',
      });
      triggerRecentBills(draftBill.customerId);
    }

    // Populate doctor (minimal)
    if (draftBill.doctorId && draftBill.doctorName) {
      setSelectedDoctor({
        id: draftBill.doctorId,
        name: draftBill.doctorName,
      } as Doctor);
    }
  }, [draftBillRes, triggerRecentBills]);

  const addToCart = (product: Product) => {
    setShowResults(false);
    setSearchTerm('');
    const existing = cart.find((item) => item.productId === product.id);
    if (existing) {
      setCart((prev) => prev.map((item) =>
        item.productId === product.id ? { ...item, quantity: Math.min(item.quantity + 1, item.maxStock) } : item
      ));
      return;
    }
    const retailPrice = product.prices?.find((p) => p.priceType === 'RETAIL')?.price;
    const mrp = product.prices?.find((p) => p.priceType === 'MRP')?.price;
    const catId = product.categoryId ?? null;
    const autoDiscount = getAutoDiscount(product.id, catId);
    setCart((prev) => [...prev, {
      productId: product.id, productName: product.name, categoryId: catId, quantity: 1,
      unitPrice: retailPrice ?? mrp ?? 0, discountPercent: autoDiscount, taxPercent: 0, maxStock: product.currentStock,
    }]);
    searchRef.current?.focus();
  };

  // Quick-add from last bought products (re-add with same price, qty 1)
  const addFromHistory = (item: { productId: number; productName: string; unitPrice: number }) => {
    const existing = cart.find((c) => c.productId === item.productId);
    if (existing) {
      setCart((prev) => prev.map((c) =>
        c.productId === item.productId ? { ...c, quantity: c.quantity + 1 } : c
      ));
    } else {
      const autoDiscount = getAutoDiscount(item.productId, null);
      setCart((prev) => [...prev, {
        productId: item.productId, productName: item.productName, categoryId: null, quantity: 1,
        unitPrice: item.unitPrice, discountPercent: autoDiscount, taxPercent: 0, maxStock: 9999,
      }]);
    }
  };

  const updateCartQty = (productId: number, qty: number) => {
    if (qty <= 0) { removeFromCart(productId); return; }
    setCart((prev) => prev.map((i) => i.productId === productId ? { ...i, quantity: Math.min(qty, i.maxStock) } : i));
  };
  const updateCartPrice = (productId: number, price: number) => {
    setCart((prev) => prev.map((i) => i.productId === productId ? { ...i, unitPrice: price } : i));
  };
  const updateCartDiscount = (productId: number, disc: number) => {
    setCart((prev) => prev.map((i) => i.productId === productId ? { ...i, discountPercent: disc } : i));
  };
  const updateCartTax = (productId: number, tax: number) => {
    setCart((prev) => prev.map((i) => i.productId === productId ? { ...i, taxPercent: tax } : i));
  };
  const removeFromCart = (productId: number) => {
    setCart((prev) => prev.filter((i) => i.productId !== productId));
  };

  // Calculations
  const subtotal = cart.reduce((s, i) => s + i.unitPrice * i.quantity, 0);
  const itemDiscountTotal = cart.reduce((s, i) => s + (i.unitPrice * i.quantity * i.discountPercent) / 100, 0);
  const taxTotal = cart.reduce((s, i) => {
    const lineAfterDisc = i.unitPrice * i.quantity * (1 - i.discountPercent / 100);
    return s + (lineAfterDisc * i.taxPercent) / 100;
  }, 0);
  const discount = Number(discountPercent) || 0;
  const billDiscountAmount = (subtotal * discount) / 100;
  const totalDiscount = itemDiscountTotal + billDiscountAmount;
  const grandTotal = subtotal + taxTotal - totalDiscount + (includePastDue ? pastDueAmount : 0);
  const totalPayments = payments.reduce((s, p) => s + (Number(p.amount) || 0), 0);
  const remaining = grandTotal - totalPayments;

  const addPaymentRow = () => setPayments((p) => [...p, { mode: 'CASH', amount: '', referenceNumber: '' }]);
  const updatePayment = (idx: number, field: keyof PaymentRow, value: string) => {
    setPayments((p) => p.map((r, i) => (i === idx ? { ...r, [field]: value } : r)));
  };
  const removePaymentRow = (idx: number) => { if (payments.length > 1) setPayments((p) => p.filter((_, i) => i !== idx)); };
  const autoFillFirstPayment = () => {
    if (payments.length === 1 && !payments[0].amount) setPayments([{ ...payments[0], amount: String(grandTotal.toFixed(2)) }]);
  };

  const handleSubmit = async (draft = false) => {
    setError(null);
    if (cart.length === 0) { setError('Add at least one product.'); return; }
    if (!draft && totalPayments <= 0) { setError('Add at least one payment.'); return; }

    let customerId = selectedCustomer?.id;

    // Auto-create new customer if inline fields are filled and no customer selected
    if (!customerId && newName.trim() && newPhone.trim()) {
      try {
        const created = await createCustomer({
          name: newName.trim(),
          phone: newPhone.trim(),
          city: newCity.trim() || undefined,
        }).unwrap();
        customerId = created.data.id;
      } catch (err) {
        const msg = err && typeof err === 'object' && 'data' in err
          ? ((err as { data?: { message?: string } }).data?.message ?? 'Failed to create customer.') : 'Failed to create customer.';
        setError(msg);
        return;
      }
    }

    const items: CreateBillItemRequest[] = cart.map((i) => ({
      productId: i.productId, quantity: i.quantity, unitPrice: i.unitPrice, discountPercentage: i.discountPercent, taxPercentage: i.taxPercent,
    }));
    const paymentsList = draft ? [] : payments.filter((p) => Number(p.amount) > 0).map((p) => ({
      paymentMode: p.mode, amount: Number(p.amount), referenceNumber: p.referenceNumber || undefined,
    }));

    try {
      // If resuming from a draft, cancel the old draft first
      if (draftId) {
        try {
          await cancelBill(Number(draftId)).unwrap();
        } catch {
          // If cancel fails (already cancelled), continue anyway
        }
      }

      const result = await createBill({
        customerId: customerId ?? undefined,
        doctorId: selectedDoctor?.id ?? undefined,
        discountPercentage: discount, items, payments: paymentsList, isDraft: draft,
      }).unwrap();

      // Settle past due: add payments to old unpaid bills to clear them
      if (includePastDue && unpaidBills.length > 0 && !draft) {
        for (const bill of unpaidBills) {
          try {
            await addPayment({
              billId: bill.id,
              data: {
                paymentMode: 'CASH',
                amount: bill.balanceAmount,
                referenceNumber: `Settled via ${result.data.billNumber}`,
              },
            }).unwrap();
          } catch {
            // Don't block success — old bill settle is best-effort
            console.warn(`Failed to settle past due on bill ${bill.billNumber}`);
          }
        }
      }

      billSubmitted.current = true;
      setSuccessBill({ id: result.data.id, billNumber: result.data.billNumber });
      setCart([]); setSelectedCustomer(null); setSelectedDoctor(null);
      setCustomerSearch(''); setDoctorSearch(''); setDiscountPercent('0');
      setPayments([{ mode: 'CASH', amount: '', referenceNumber: '' }]);
      setNewName(''); setNewPhone(''); setNewCity('');
      setIncludePastDue(false);
      nameManuallyEdited.current = false;
    } catch (err) {
      const msg = err && typeof err === 'object' && 'data' in err
        ? ((err as { data?: { message?: string } }).data?.message ?? 'Failed to create bill.') : 'Failed to create bill.';
      setError(msg);
    }
  };

  // Success state
  if (successBill) {
    return (
      <div className="pos">
        <div className="pos__success">
          <Card><CardBody>
            <div className="pos__success-content">
              <div className="pos__success-icon">&#10003;</div>
              <h2 className="pos__success-title">Bill Created Successfully</h2>
              <p className="pos__success-number">Bill #{successBill.billNumber}</p>
              <div className="pos__success-actions">
                <Button variant="primary" onClick={() => navigate(`/billing/${successBill.id}`)}>View Bill</Button>
                <Button variant="outline" onClick={() => setSuccessBill(null)}>New Bill</Button>
                <Button variant="ghost" onClick={() => navigate('/billing')}>All Bills</Button>
              </div>
            </div>
          </CardBody></Card>
        </div>
      </div>
    );
  }

  return (
    <div className="pos">
      <div className="pos__header">
        <h1 className="pos__title">{draftId ? `Continue Draft — ${draftBillRes?.data?.billNumber ?? ''}` : 'Point of Sale'}</h1>
        <Button variant="ghost" onClick={() => navigate('/billing')}>&larr; Bills</Button>
      </div>

      {/* ── Customer Section ── */}
      {selectedCustomer ? (
        <div className="pos__customer-header">
          <div className="pos__customer-header-main">
            <div className="pos__customer-avatar">
              {selectedCustomer.name.charAt(0).toUpperCase()}
            </div>
            <div className="pos__customer-details">
              <div className="pos__customer-name-row">
                <h2 className="pos__customer-name">{selectedCustomer.name}</h2>
                {selectedCustomer.customerType !== 'REGULAR' && (
                  <Badge variant="primary">{selectedCustomer.customerType}</Badge>
                )}
                {pastDueAmount > 0 && (
                  <Badge variant="danger">Due: {formatCurrency(pastDueAmount)}</Badge>
                )}
                <button className="pos__clear-btn" onClick={clearCustomer}>&times;</button>
              </div>
              <div className="pos__customer-meta">
                <span>{selectedCustomer.phone}</span>
                {selectedCustomer.email && <span>{selectedCustomer.email}</span>}
                {selectedCustomer.city && <span>{selectedCustomer.city}</span>}
              </div>
              {selectedCustomer.allergies && (
                <div className="pos__allergy-warn">Allergies: {selectedCustomer.allergies}</div>
              )}
            </div>
            <div className="pos__customer-stats">
              <div className="pos__customer-stat">
                <span className="pos__customer-stat-value">{formatCurrency(selectedCustomer.walletBalance ?? 0)}</span>
                <span className="pos__customer-stat-label">Wallet</span>
              </div>
            </div>
          </div>
          {/* Doctor compact */}
          <div className="pos__doctor-compact">
            {selectedDoctor ? (
              <div className="pos__doctor-selected">
                <span className="pos__doctor-label">Dr. {selectedDoctor.name}</span>
                <span className="pos__doctor-meta">{selectedDoctor.specialization ?? ''}</span>
                <button className="pos__clear-btn pos__clear-btn--sm" onClick={clearDoctor}>&times;</button>
              </div>
            ) : (
              <div className="pos__doctor-search-compact">
                <Input placeholder="Doctor (optional)..." value={doctorSearch}
                  onChange={(e) => { setDoctorSearch(e.target.value); setShowDoctorResults(e.target.value.trim().length >= 1); }}
                  onFocus={() => filteredDoctors.length > 0 && setShowDoctorResults(true)}
                  onBlur={() => setTimeout(() => setShowDoctorResults(false), 200)} />
                {showDoctorResults && filteredDoctors.length > 0 && (
                  <div className="pos__entity-dropdown pos__entity-dropdown--compact">
                    {filteredDoctors.map((d) => (
                      <button key={d.id} className="pos__entity-option" onMouseDown={() => selectDoctor(d)}>
                        <span className="pos__entity-option-name">Dr. {d.name}</span>
                        <span className="pos__entity-option-meta">{d.specialization ?? ''}</span>
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      ) : (
        <Card className="pos__customer-search-card">
          <CardBody>
            <div className="pos__customer-search-row">
              <div className="pos__customer-search-field">
                <label className="pos__banner-label">Customer</label>
                <div className="pos__entity-search-wrapper">
                  <Input placeholder="Search customer by name or phone..." value={customerSearch} onChange={handleCustomerSearch}
                    onFocus={() => customerResults.length > 0 && setShowCustomerResults(true)}
                    onBlur={() => setTimeout(() => setShowCustomerResults(false), 200)} fullWidth />
                  {showCustomerResults && customerResults.length > 0 && (
                    <div className="pos__entity-dropdown">
                      {customerResults.map((c) => (
                        <button key={c.id} className="pos__entity-option" onMouseDown={() => selectCustomer(c)}>
                          <div className="pos__entity-option-left">
                            <span className="pos__entity-option-name">{c.name}</span>
                            <span className="pos__entity-option-meta">{c.phone} {c.city ? `| ${c.city}` : ''}</span>
                          </div>
                          {c.customerType !== 'REGULAR' && <Badge variant="primary">{c.customerType}</Badge>}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </div>
              <div className="pos__doctor-search-inline">
                <label className="pos__banner-label">Doctor (Optional)</label>
                <div className="pos__entity-search-wrapper">
                  <Input placeholder="Search doctor..." value={doctorSearch}
                    onChange={(e) => { setDoctorSearch(e.target.value); setShowDoctorResults(e.target.value.trim().length >= 1); }}
                    onFocus={() => filteredDoctors.length > 0 && setShowDoctorResults(true)}
                    onBlur={() => setTimeout(() => setShowDoctorResults(false), 200)} fullWidth />
                  {showDoctorResults && filteredDoctors.length > 0 && (
                    <div className="pos__entity-dropdown">
                      {filteredDoctors.map((d) => (
                        <button key={d.id} className="pos__entity-option" onMouseDown={() => selectDoctor(d)}>
                          <span className="pos__entity-option-name">Dr. {d.name}</span>
                          <span className="pos__entity-option-meta">{d.specialization ?? ''} {d.clinicName ? `| ${d.clinicName}` : ''}</span>
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>
            {/* Always-visible new customer fields */}
            <div className="pos__inline-customer-fields">
              <span className="pos__inline-customer-label">Or create new:</span>
              <Input placeholder="Name" value={newName} onChange={(e) => { nameManuallyEdited.current = true; setNewName(e.target.value); }} />
              <Input placeholder="Phone (10 digits)" type="tel" value={newPhone} onChange={(e) => setNewPhone(e.target.value)} />
              <Input placeholder="City" value={newCity} onChange={(e) => setNewCity(e.target.value)} />
            </div>
            {newName && newPhone && (
              <p className="pos__new-customer-note">New customer will be auto-saved on bill creation.</p>
            )}
          </CardBody>
        </Card>
      )}

      {/* ── Allergy / Notes Marquee Banner ── */}
      {selectedCustomer && (selectedCustomer.allergies || selectedCustomer.notes) && (
        <div className="pos__marquee-banner">
          <span className="pos__marquee-icon">&#9888;</span>
          <div className="pos__marquee-track">
            <span className="pos__marquee-text">
              {selectedCustomer.allergies && <><strong>ALLERGIES:</strong> {selectedCustomer.allergies}</>}
              {selectedCustomer.allergies && selectedCustomer.notes && <span className="pos__marquee-sep">&#x2022;</span>}
              {selectedCustomer.notes && <><strong>NOTE:</strong> {selectedCustomer.notes}</>}
            </span>
          </div>
        </div>
      )}

      {error && <Alert type="error" onClose={() => setError(null)}>{error}</Alert>}

      <div className="pos__layout">
        {/* LEFT: Product Search & Cart */}
        <div className="pos__left">
          <Card className="pos__search-card"><CardBody>
            <div className="pos__search-wrapper">
              <Input ref={searchRef} placeholder="Search products by name, barcode, or manufacturer..." value={searchTerm}
                onChange={handleSearchChange} onFocus={() => searchResults.length > 0 && setShowResults(true)}
                onBlur={() => setTimeout(() => setShowResults(false), 200)} fullWidth />
              {showResults && searchResults.length > 0 && (
                <div className="pos__search-results">
                  {searchResults.map((product) => (
                    <button key={product.id} className="pos__search-result" onMouseDown={() => addToCart(product)}>
                      <div className="pos__search-result-info">
                        <span className="pos__search-result-name">{product.name}</span>
                        <span className="pos__search-result-meta">{product.manufacturer ?? ''} | Stock: {product.currentStock} {product.unit}</span>
                      </div>
                      <span className="pos__search-result-price">
                        {formatCurrency(product.prices?.find((p) => p.priceType === 'RETAIL')?.price ?? product.prices?.find((p) => p.priceType === 'MRP')?.price ?? 0)}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>
          </CardBody></Card>

          <Card className="pos__cart-card">
            <CardHeader><h2 className="pos__section-title">Items ({cart.length})</h2></CardHeader>
            <CardBody>
              {cart.length === 0 ? (
                <div className="pos__cart-empty">Search and add products to start billing</div>
              ) : (
                <div className="pos__cart-table-wrapper">
                  <table className="pos__cart-table">
                    <thead><tr><th>Product</th><th>Qty</th><th>Price</th><th>Disc %</th><th>Tax %</th><th>Amount</th><th></th></tr></thead>
                    <tbody>
                      {cart.map((item) => {
                        const lineSubtotal = item.unitPrice * item.quantity;
                        const lineDiscAmt = lineSubtotal * item.discountPercent / 100;
                        const lineAfterDisc = lineSubtotal - lineDiscAmt;
                        const lineTax = lineAfterDisc * item.taxPercent / 100;
                        const lineTotal = lineAfterDisc + lineTax;
                        return (
                          <tr key={item.productId}>
                            <td className="pos__cart-product-name">{item.productName}</td>
                            <td><input type="number" className="pos__cart-input pos__cart-input--qty" value={item.quantity} min={1} max={item.maxStock} onChange={(e) => updateCartQty(item.productId, Number(e.target.value))} /></td>
                            <td><input type="number" className="pos__cart-input pos__cart-input--price" value={item.unitPrice} min={0} step={0.01} onChange={(e) => updateCartPrice(item.productId, Number(e.target.value))} /></td>
                            <td><input type="number" className={`pos__cart-input pos__cart-input--disc${item.discountPercent > 0 ? ' pos__cart-input--has-disc' : ''}`} value={item.discountPercent} min={0} max={100} step={0.01} onChange={(e) => updateCartDiscount(item.productId, Number(e.target.value))} /></td>
                            <td><input type="number" className="pos__cart-input pos__cart-input--tax" value={item.taxPercent} min={0} max={28} onChange={(e) => updateCartTax(item.productId, Number(e.target.value))} /></td>
                            <td className="pos__cart-amount">{formatCurrency(lineTotal)}</td>
                            <td><button className="pos__cart-remove" onClick={() => removeFromCart(item.productId)}>&times;</button></td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              )}
            </CardBody>
          </Card>
        </div>

        {/* RIGHT: Quick Re-order, Past Due, Summary, Payment */}
        <div className="pos__right">
          {/* Last Bought Products — clickable to re-add */}
          {selectedCustomer && lastBoughtProducts.length > 0 && (
            <Card className="pos__reorder-card">
              <CardHeader><h2 className="pos__section-title">Buy Again</h2></CardHeader>
              <CardBody>
                <div className="pos__reorder-list">
                  {lastBoughtProducts.map((item) => (
                    <button
                      key={item.productId}
                      className="pos__reorder-item"
                      onClick={() => addFromHistory(item)}
                      title={`Add ${item.productName} to cart`}
                    >
                      <span className="pos__reorder-name">{item.productName}</span>
                      <span className="pos__reorder-price">{formatCurrency(item.unitPrice)}</span>
                    </button>
                  ))}
                </div>
              </CardBody>
            </Card>
          )}

          {/* Past Due Alert */}
          {selectedCustomer && pastDueAmount > 0 && (
            <div className="pos__past-due">
              <div className="pos__past-due-info">
                <span className="pos__past-due-label">Past Due Amount</span>
                <span className="pos__past-due-amount">{formatCurrency(pastDueAmount)}</span>
              </div>
              <label className="pos__past-due-toggle">
                <input
                  type="checkbox"
                  checked={includePastDue}
                  onChange={(e) => setIncludePastDue(e.target.checked)}
                />
                <span>Include in this bill</span>
              </label>
            </div>
          )}

          <Card className="pos__summary-card">
            <CardHeader><h2 className="pos__section-title">Bill Summary</h2></CardHeader>
            <CardBody>
              <div className="pos__summary-rows">
                <div className="pos__summary-row"><span>Subtotal</span><span>{formatCurrency(subtotal)}</span></div>
                {itemDiscountTotal > 0 && (
                  <div className="pos__summary-row pos__summary-row--discount">
                    <span>Item Discounts</span>
                    <span>-{formatCurrency(itemDiscountTotal)}</span>
                  </div>
                )}
                <div className="pos__summary-row"><span>Tax</span><span>{formatCurrency(taxTotal)}</span></div>
                <div className="pos__summary-row pos__summary-row--discount">
                  <div className="pos__discount-input"><span>Extra Disc.</span><input type="number" className="pos__cart-input pos__cart-input--discount" value={discountPercent} min={0} max={100} onChange={(e) => setDiscountPercent(e.target.value)} /><span>%</span></div>
                  <span>-{formatCurrency(billDiscountAmount)}</span>
                </div>
                {includePastDue && pastDueAmount > 0 && (
                  <div className="pos__summary-row pos__summary-row--due">
                    <span>Past Due</span>
                    <span>{formatCurrency(pastDueAmount)}</span>
                  </div>
                )}
                <div className="pos__summary-row pos__summary-row--total"><span>Grand Total</span><span>{formatCurrency(grandTotal)}</span></div>
              </div>
            </CardBody>
          </Card>

          <Card className="pos__payment-card">
            <CardHeader><div className="pos__payment-header"><h2 className="pos__section-title">Payment</h2><Button variant="ghost" size="sm" onClick={addPaymentRow}>+ Add</Button></div></CardHeader>
            <CardBody>
              <div className="pos__payment-rows">
                {payments.map((payment, idx) => (
                  <div key={idx} className="pos__payment-row">
                    <select className="pos__payment-select" value={payment.mode} onChange={(e) => updatePayment(idx, 'mode', e.target.value)}>
                      {PAYMENT_MODES.map((m) => (<option key={m.value} value={m.value}>{m.label}</option>))}
                    </select>
                    <input type="number" className="pos__cart-input" placeholder="Amount" value={payment.amount} min={0} step={0.01} onFocus={() => idx === 0 && autoFillFirstPayment()} onChange={(e) => updatePayment(idx, 'amount', e.target.value)} />
                    {(payment.mode === 'CARD' || payment.mode === 'UPI') && (
                      <input type="text" className="pos__cart-input" placeholder="Ref #" value={payment.referenceNumber} onChange={(e) => updatePayment(idx, 'referenceNumber', e.target.value)} />
                    )}
                    {payments.length > 1 && <button className="pos__cart-remove" onClick={() => removePaymentRow(idx)}>&times;</button>}
                  </div>
                ))}
              </div>
              <div className="pos__payment-summary">
                <div className="pos__summary-row"><span>Paid</span><span>{formatCurrency(totalPayments)}</span></div>
                {remaining > 0.01 && <div className="pos__summary-row pos__summary-row--remaining"><span>Remaining</span><span>{formatCurrency(remaining)}</span></div>}
              </div>
            </CardBody>
          </Card>

          <div className="pos__submit-actions">
            <Button variant="primary" size="lg" fullWidth onClick={() => handleSubmit(false)} loading={creating} disabled={cart.length === 0}>Create Bill</Button>
            <Button variant="outline" fullWidth onClick={() => handleSubmit(true)} loading={creating} disabled={cart.length === 0}>Save as Draft</Button>
          </div>
        </div>
      </div>
    </div>
  );
}
