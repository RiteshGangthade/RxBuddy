import { useState, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Card, CardHeader, CardBody, Button, Input, Select } from '../../../shared/components/ui';
import { Spinner, Alert } from '../../../shared/components/feedback';
import {
  useGetCustomerByIdQuery,
  useCreateCustomerMutation,
  useUpdateCustomerMutation,
} from '../customerApi';
import './CustomerFormPage.css';

const GENDER_OPTIONS = [
  { value: '', label: 'Select Gender' },
  { value: 'MALE', label: 'Male' },
  { value: 'FEMALE', label: 'Female' },
  { value: 'OTHER', label: 'Other' },
];

const CUSTOMER_TYPE_OPTIONS = [
  { value: 'REGULAR', label: 'Regular' },
  { value: 'WHOLESALE', label: 'Wholesale' },
  { value: 'VIP', label: 'VIP' },
];

export default function CustomerFormPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEdit = !!id;

  const { data: customerRes, isLoading: customerLoading } = useGetCustomerByIdQuery(
    Number(id),
    { skip: !isEdit }
  );

  const [createCustomer, { isLoading: creating }] = useCreateCustomerMutation();
  const [updateCustomer, { isLoading: updating }] = useUpdateCustomerMutation();

  const [error, setError] = useState<string | null>(null);

  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [addressLine, setAddressLine] = useState('');
  const [city, setCity] = useState('');
  const [state, setState] = useState('');
  const [pincode, setPincode] = useState('');
  const [dob, setDob] = useState('');
  const [gender, setGender] = useState('');
  const [customerType, setCustomerType] = useState('REGULAR');
  const [allergies, setAllergies] = useState('');
  const [notes, setNotes] = useState('');

  useEffect(() => {
    if (!customerRes?.data) return;
    const c = customerRes.data;
    setName(c.name);
    setPhone(c.phone);
    setEmail(c.email ?? '');
    setAddressLine(c.addressLine ?? '');
    setCity(c.city ?? '');
    setState(c.state ?? '');
    setPincode(c.pincode ?? '');
    setDob(c.dob ?? '');
    setGender(c.gender ?? '');
    setCustomerType(c.customerType);
    setAllergies(c.allergies ?? '');
    setNotes(c.notes ?? '');
  }, [customerRes]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!name.trim() || !phone.trim()) {
      setError('Name and phone are required.');
      return;
    }

    const payload = {
      name: name.trim(),
      phone: phone.trim(),
      email: email.trim() || undefined,
      addressLine: addressLine.trim() || undefined,
      city: city.trim() || undefined,
      state: state.trim() || undefined,
      pincode: pincode.trim() || undefined,
      dob: dob || undefined,
      gender: gender || undefined,
      customerType,
      allergies: allergies.trim() || undefined,
      notes: notes.trim() || undefined,
    };

    try {
      if (isEdit) {
        await updateCustomer({ id: Number(id), data: payload }).unwrap();
      } else {
        await createCustomer(payload).unwrap();
      }
      navigate('/customers');
    } catch (err) {
      const message =
        err && typeof err === 'object' && 'data' in err
          ? ((err as { data?: { message?: string } }).data?.message ?? 'Operation failed.')
          : 'Operation failed. Please try again.';
      setError(message);
    }
  };

  if (isEdit && customerLoading) {
    return (
      <div className="customer-form__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  const saving = creating || updating;

  return (
    <div className="customer-form">
      <div className="customer-form__header">
        <Button variant="ghost" onClick={() => navigate('/customers')}>
          &larr; Back to Customers
        </Button>
        <h1 className="customer-form__title">
          {isEdit ? 'Edit Customer' : 'New Customer'}
        </h1>
      </div>

      {error && <Alert type="error" onClose={() => setError(null)}>{error}</Alert>}

      <form onSubmit={handleSubmit} className="customer-form__form">
        <Card>
          <CardHeader>
            <h2 className="customer-form__section-title">Personal Information</h2>
          </CardHeader>
          <CardBody>
            <div className="customer-form__grid">
              <Input label="Name *" value={name} onChange={(e) => setName(e.target.value)} fullWidth required />
              <Input label="Phone *" value={phone} onChange={(e) => setPhone(e.target.value)} fullWidth required />
              <Input label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} fullWidth />
              <Input label="Date of Birth" type="date" value={dob} onChange={(e) => setDob(e.target.value)} fullWidth />
              <Select label="Gender" options={GENDER_OPTIONS} value={gender} onChange={(e) => setGender(e.target.value)} fullWidth />
              <Select label="Customer Type" options={CUSTOMER_TYPE_OPTIONS} value={customerType} onChange={(e) => setCustomerType(e.target.value)} fullWidth />
            </div>
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="customer-form__section-title">Address</h2>
          </CardHeader>
          <CardBody>
            <div className="customer-form__grid">
              <Input label="Address Line" value={addressLine} onChange={(e) => setAddressLine(e.target.value)} fullWidth />
              <Input label="City" value={city} onChange={(e) => setCity(e.target.value)} fullWidth />
              <Input label="State" value={state} onChange={(e) => setState(e.target.value)} fullWidth />
              <Input label="Pincode" value={pincode} onChange={(e) => setPincode(e.target.value)} fullWidth />
            </div>
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="customer-form__section-title">Additional Info</h2>
          </CardHeader>
          <CardBody>
            <div className="customer-form__grid customer-form__grid--full">
              <div className="customer-form__textarea-group">
                <label className="customer-form__label">Allergies</label>
                <textarea
                  className="customer-form__textarea"
                  value={allergies}
                  onChange={(e) => setAllergies(e.target.value)}
                  rows={3}
                  placeholder="List known allergies..."
                />
              </div>
              <div className="customer-form__textarea-group">
                <label className="customer-form__label">Notes</label>
                <textarea
                  className="customer-form__textarea"
                  value={notes}
                  onChange={(e) => setNotes(e.target.value)}
                  rows={3}
                  placeholder="Additional notes..."
                />
              </div>
            </div>
          </CardBody>
        </Card>

        <div className="customer-form__actions">
          <Button variant="outline" type="button" onClick={() => navigate('/customers')}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" loading={saving}>
            {isEdit ? 'Update Customer' : 'Create Customer'}
          </Button>
        </div>
      </form>
    </div>
  );
}
