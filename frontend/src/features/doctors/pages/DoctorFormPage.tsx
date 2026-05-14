import { useState, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Card, CardHeader, CardBody, Button, Input, Select } from '../../../shared/components/ui';
import { Spinner, Alert } from '../../../shared/components/feedback';
import { useGetDoctorByIdQuery, useCreateDoctorMutation, useUpdateDoctorMutation } from '../doctorApi';
import './DoctorFormPage.css';

const COMMISSION_TYPE_OPTIONS = [
  { value: 'PERCENTAGE', label: 'Percentage' },
  { value: 'FLAT', label: 'Flat Amount' },
];

export default function DoctorFormPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEdit = !!id;

  const { data: doctorRes, isLoading: doctorLoading } = useGetDoctorByIdQuery(
    Number(id),
    { skip: !isEdit }
  );

  const [createDoctor, { isLoading: creating }] = useCreateDoctorMutation();
  const [updateDoctor, { isLoading: updating }] = useUpdateDoctorMutation();

  const [error, setError] = useState<string | null>(null);

  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [specialization, setSpecialization] = useState('');
  const [clinicName, setClinicName] = useState('');
  const [registrationNumber, setRegistrationNumber] = useState('');
  const [addressLine, setAddressLine] = useState('');
  const [city, setCity] = useState('');
  const [state, setState] = useState('');
  const [pincode, setPincode] = useState('');
  const [commissionType, setCommissionType] = useState('PERCENTAGE');
  const [commissionValue, setCommissionValue] = useState('0');

  useEffect(() => {
    if (!doctorRes?.data) return;
    const d = doctorRes.data;
    setName(d.name);
    setPhone(d.phone);
    setEmail(d.email ?? '');
    setSpecialization(d.specialization ?? '');
    setClinicName(d.clinicName ?? '');
    setRegistrationNumber(d.registrationNumber ?? '');
    setAddressLine(d.addressLine ?? '');
    setCity(d.city ?? '');
    setState(d.state ?? '');
    setPincode(d.pincode ?? '');
    setCommissionType(d.commissionType);
    setCommissionValue(String(d.commissionValue));
  }, [doctorRes]);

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
      specialization: specialization.trim() || undefined,
      clinicName: clinicName.trim() || undefined,
      registrationNumber: registrationNumber.trim() || undefined,
      addressLine: addressLine.trim() || undefined,
      city: city.trim() || undefined,
      state: state.trim() || undefined,
      pincode: pincode.trim() || undefined,
      commissionType,
      commissionValue: Number(commissionValue) || 0,
    };

    try {
      if (isEdit) {
        await updateDoctor({ id: Number(id), data: payload }).unwrap();
      } else {
        await createDoctor(payload).unwrap();
      }
      navigate('/doctors');
    } catch (err) {
      const message =
        err && typeof err === 'object' && 'data' in err
          ? ((err as { data?: { message?: string } }).data?.message ?? 'Operation failed.')
          : 'Operation failed. Please try again.';
      setError(message);
    }
  };

  if (isEdit && doctorLoading) {
    return (
      <div className="doctor-form__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  const saving = creating || updating;

  return (
    <div className="doctor-form">
      <div className="doctor-form__header">
        <Button variant="ghost" onClick={() => navigate('/doctors')}>
          &larr; Back to Doctors
        </Button>
        <h1 className="doctor-form__title">
          {isEdit ? 'Edit Doctor' : 'New Doctor'}
        </h1>
      </div>

      {error && <Alert type="error" onClose={() => setError(null)}>{error}</Alert>}

      <form onSubmit={handleSubmit} className="doctor-form__form">
        <Card>
          <CardHeader>
            <h2 className="doctor-form__section-title">Doctor Information</h2>
          </CardHeader>
          <CardBody>
            <div className="doctor-form__grid">
              <Input label="Name *" value={name} onChange={(e) => setName(e.target.value)} fullWidth required />
              <Input label="Phone *" value={phone} onChange={(e) => setPhone(e.target.value)} fullWidth required />
              <Input label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} fullWidth />
              <Input label="Specialization" value={specialization} onChange={(e) => setSpecialization(e.target.value)} fullWidth />
              <Input label="Clinic Name" value={clinicName} onChange={(e) => setClinicName(e.target.value)} fullWidth />
              <Input label="Registration Number" value={registrationNumber} onChange={(e) => setRegistrationNumber(e.target.value)} fullWidth />
            </div>
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="doctor-form__section-title">Address</h2>
          </CardHeader>
          <CardBody>
            <div className="doctor-form__grid">
              <Input label="Address Line" value={addressLine} onChange={(e) => setAddressLine(e.target.value)} fullWidth />
              <Input label="City" value={city} onChange={(e) => setCity(e.target.value)} fullWidth />
              <Input label="State" value={state} onChange={(e) => setState(e.target.value)} fullWidth />
              <Input label="Pincode" value={pincode} onChange={(e) => setPincode(e.target.value)} fullWidth />
            </div>
          </CardBody>
        </Card>

        <Card>
          <CardHeader>
            <h2 className="doctor-form__section-title">Commission</h2>
          </CardHeader>
          <CardBody>
            <div className="doctor-form__grid doctor-form__grid--half">
              <Select
                label="Commission Type"
                options={COMMISSION_TYPE_OPTIONS}
                value={commissionType}
                onChange={(e) => setCommissionType(e.target.value)}
                fullWidth
              />
              <Input
                label={commissionType === 'PERCENTAGE' ? 'Commission (%)' : 'Commission Amount'}
                type="number"
                min="0"
                step={commissionType === 'PERCENTAGE' ? '0.1' : '1'}
                value={commissionValue}
                onChange={(e) => setCommissionValue(e.target.value)}
                fullWidth
              />
            </div>
          </CardBody>
        </Card>

        <div className="doctor-form__actions">
          <Button variant="outline" type="button" onClick={() => navigate('/doctors')}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" loading={saving}>
            {isEdit ? 'Update Doctor' : 'Create Doctor'}
          </Button>
        </div>
      </form>
    </div>
  );
}
