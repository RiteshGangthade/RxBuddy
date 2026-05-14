import { useState } from 'react';
import { Card, CardBody, Button, Badge, Input, Modal } from '../../../shared/components/ui';
import { Spinner, Alert } from '../../../shared/components/feedback';
import {
  useGetStoresQuery,
  useCreateStoreMutation,
  useUpdateStoreMutation,
  useToggleStoreActiveMutation,
  type Store,
} from '../storeApi';
import './StoresPage.css';

export default function StoresPage() {
  const { data: response, isLoading, error } = useGetStoresQuery();
  const [createStore, { isLoading: creating }] = useCreateStoreMutation();
  const [updateStore, { isLoading: updatingStore }] = useUpdateStoreMutation();
  const [toggleActive] = useToggleStoreActiveMutation();

  const [showModal, setShowModal] = useState(false);
  const [editingStore, setEditingStore] = useState<Store | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  // Form fields
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [addressLine, setAddressLine] = useState('');
  const [city, setCity] = useState('');
  const [state, setState] = useState('');
  const [pincode, setPincode] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');

  const stores = response?.data ?? [];

  const openAddModal = () => {
    setEditingStore(null);
    setName('');
    setCode('');
    setAddressLine('');
    setCity('');
    setState('');
    setPincode('');
    setPhone('');
    setEmail('');
    setFormError(null);
    setShowModal(true);
  };

  const openEditModal = (store: Store) => {
    setEditingStore(store);
    setName(store.name);
    setCode(store.code);
    setAddressLine(store.addressLine ?? '');
    setCity(store.city ?? '');
    setState(store.state ?? '');
    setPincode(store.pincode ?? '');
    setPhone(store.phone ?? '');
    setEmail(store.email ?? '');
    setFormError(null);
    setShowModal(true);
  };

  const handleSave = async () => {
    setFormError(null);
    if (!name.trim() || !code.trim()) {
      setFormError('Name and code are required.');
      return;
    }

    const payload = {
      name: name.trim(),
      code: code.trim(),
      addressLine: addressLine.trim() || undefined,
      city: city.trim() || undefined,
      state: state.trim() || undefined,
      pincode: pincode.trim() || undefined,
      phone: phone.trim() || undefined,
      email: email.trim() || undefined,
    };

    try {
      if (editingStore) {
        await updateStore({ id: editingStore.id, data: payload }).unwrap();
      } else {
        await createStore(payload).unwrap();
      }
      setShowModal(false);
    } catch {
      setFormError('Failed to save store.');
    }
  };

  const handleToggle = async (id: number) => {
    try {
      await toggleActive(id).unwrap();
    } catch {
      /* silent */
    }
  };

  if (isLoading) {
    return (
      <div className="stores-page__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="stores-page">
      <div className="stores-page__header">
        <h1 className="stores-page__title">Stores</h1>
        <Button variant="primary" onClick={openAddModal}>Add Store</Button>
      </div>

      {error && <Alert type="error">Failed to load stores.</Alert>}

      <div className="stores-page__grid">
        {stores.length === 0 ? (
          <Card>
            <CardBody>
              <p className="stores-page__empty">No stores configured.</p>
            </CardBody>
          </Card>
        ) : (
          stores.map((store) => (
            <Card key={store.id} className="stores-page__card">
              <CardBody>
                <div className="stores-page__card-header">
                  <h3 className="stores-page__store-name">{store.name}</h3>
                  <div className="stores-page__badges">
                    {store.isPrimary && <Badge variant="primary">Primary</Badge>}
                    <Badge variant={store.active ? 'success' : 'default'}>
                      {store.active ? 'Active' : 'Inactive'}
                    </Badge>
                  </div>
                </div>
                <p className="stores-page__store-code">Code: {store.code}</p>
                {store.addressLine && (
                  <p className="stores-page__store-address">
                    {store.addressLine}
                    {store.city ? `, ${store.city}` : ''}
                    {store.state ? `, ${store.state}` : ''}
                    {store.pincode ? ` - ${store.pincode}` : ''}
                  </p>
                )}
                {store.phone && (
                  <p className="stores-page__store-phone">{store.phone}</p>
                )}
                <div className="stores-page__card-actions">
                  <Button variant="ghost" size="sm" onClick={() => openEditModal(store)}>
                    Edit
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => handleToggle(store.id)}
                  >
                    {store.active ? 'Deactivate' : 'Activate'}
                  </Button>
                </div>
              </CardBody>
            </Card>
          ))
        )}
      </div>

      <Modal
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        title={editingStore ? 'Edit Store' : 'Add Store'}
        size="lg"
        footer={
          <div className="stores-page__modal-footer">
            <Button variant="outline" onClick={() => setShowModal(false)}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handleSave} loading={creating || updatingStore}>
              {editingStore ? 'Update' : 'Create'}
            </Button>
          </div>
        }
      >
        {formError && <Alert type="error" onClose={() => setFormError(null)}>{formError}</Alert>}
        <div className="stores-page__modal-form">
          <Input label="Store Name *" value={name} onChange={(e) => setName(e.target.value)} fullWidth />
          <Input label="Store Code *" value={code} onChange={(e) => setCode(e.target.value)} fullWidth />
          <Input label="Address Line" value={addressLine} onChange={(e) => setAddressLine(e.target.value)} fullWidth />
          <div className="stores-page__modal-row">
            <Input label="City" value={city} onChange={(e) => setCity(e.target.value)} fullWidth />
            <Input label="State" value={state} onChange={(e) => setState(e.target.value)} fullWidth />
          </div>
          <div className="stores-page__modal-row">
            <Input label="Pincode" value={pincode} onChange={(e) => setPincode(e.target.value)} fullWidth />
            <Input label="Phone" value={phone} onChange={(e) => setPhone(e.target.value)} fullWidth />
          </div>
          <Input label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} fullWidth />
        </div>
      </Modal>
    </div>
  );
}
