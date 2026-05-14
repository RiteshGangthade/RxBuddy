import { useState, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Card, CardHeader, CardBody, Button, Input, Select } from '../../../../shared/components/ui';
import { Spinner, Alert } from '../../../../shared/components/feedback';
import { useGetProductByIdQuery, useCreateProductMutation, useUpdateProductMutation } from '../productApi';
import { useGetCategoriesQuery } from '../../categories/categoryApi';
import './ProductFormPage.css';

const DRUG_SCHEDULES = [
  { value: '', label: 'Select Schedule' },
  { value: 'OTC', label: 'OTC (Over the Counter)' },
  { value: 'H', label: 'Schedule H' },
  { value: 'H1', label: 'Schedule H1' },
  { value: 'X', label: 'Schedule X' },
];

const UNITS = [
  { value: 'PCS', label: 'Pieces' },
  { value: 'STRIP', label: 'Strip' },
  { value: 'BOTTLE', label: 'Bottle' },
  { value: 'BOX', label: 'Box' },
  { value: 'TUBE', label: 'Tube' },
];

interface PriceRow {
  priceType: string;
  price: string;
}

const INITIAL_PRICES: PriceRow[] = [
  { priceType: 'MRP', price: '' },
  { priceType: 'RETAIL', price: '' },
  { priceType: 'WHOLESALE', price: '' },
  { priceType: 'PURCHASE', price: '' },
];

export default function ProductFormPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEdit = !!id;

  const { data: productRes, isLoading: productLoading } = useGetProductByIdQuery(
    Number(id),
    { skip: !isEdit }
  );
  const { data: categoriesRes } = useGetCategoriesQuery();

  const [createProduct, { isLoading: creating }] = useCreateProductMutation();
  const [updateProduct, { isLoading: updating }] = useUpdateProductMutation();

  const [error, setError] = useState<string | null>(null);

  // Form fields
  const [name, setName] = useState('');
  const [genericName, setGenericName] = useState('');
  const [manufacturer, setManufacturer] = useState('');
  const [sku, setSku] = useState('');
  const [barcode, setBarcode] = useState('');
  const [hsnCode, setHsnCode] = useState('');
  const [drugSchedule, setDrugSchedule] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [unit, setUnit] = useState('PCS');
  const [description, setDescription] = useState('');
  const [reorderLevel, setReorderLevel] = useState('10');
  const [storageCondition, setStorageCondition] = useState('');
  const [prices, setPrices] = useState<PriceRow[]>(INITIAL_PRICES);

  // Populate on edit
  useEffect(() => {
    if (!productRes?.data) return;
    const p = productRes.data;
    setName(p.name);
    setGenericName(p.genericName ?? '');
    setManufacturer(p.manufacturer ?? '');
    setSku(p.sku ?? '');
    setBarcode(p.barcode ?? '');
    setHsnCode(p.hsnCode ?? '');
    setDrugSchedule(p.drugSchedule ?? '');
    setCategoryId(p.categoryId ? String(p.categoryId) : '');
    setUnit(p.unit);
    setDescription(p.description ?? '');
    setReorderLevel(String(p.reorderLevel));
    setStorageCondition(p.storageCondition ?? '');
    if (p.prices?.length) {
      setPrices(
        INITIAL_PRICES.map((row) => {
          const existing = p.prices.find((ep) => ep.priceType === row.priceType);
          return existing ? { ...row, price: String(existing.price) } : row;
        })
      );
    }
  }, [productRes]);

  const categoryOptions = [
    { value: '', label: 'Select Category' },
    ...(categoriesRes?.data?.map((c) => ({ value: String(c.id), label: c.name })) ?? []),
  ];

  const handlePriceChange = (index: number, value: string) => {
    setPrices((prev) => prev.map((p, i) => (i === index ? { ...p, price: value } : p)));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!name.trim()) {
      setError('Product name is required.');
      return;
    }

    const pricesPayload = prices
      .filter((p) => p.price && Number(p.price) > 0)
      .map((p) => ({ priceType: p.priceType, price: Number(p.price) }));

    const payload = {
      name: name.trim(),
      genericName: genericName.trim() || undefined,
      manufacturer: manufacturer.trim() || undefined,
      sku: sku.trim() || undefined,
      barcode: barcode.trim() || undefined,
      hsnCode: hsnCode.trim() || undefined,
      drugSchedule: drugSchedule || undefined,
      categoryId: categoryId ? Number(categoryId) : undefined,
      unit,
      description: description.trim() || undefined,
      reorderLevel: Number(reorderLevel) || 10,
      storageCondition: storageCondition.trim() || undefined,
      prices: pricesPayload,
    };

    try {
      if (isEdit) {
        await updateProduct({ id: Number(id), data: payload }).unwrap();
      } else {
        await createProduct(payload).unwrap();
      }
      navigate('/products');
    } catch (err) {
      const message =
        err && typeof err === 'object' && 'data' in err
          ? ((err as { data?: { message?: string } }).data?.message ?? 'Operation failed.')
          : 'Operation failed. Please try again.';
      setError(message);
    }
  };

  if (isEdit && productLoading) {
    return (
      <div className="product-form__loading">
        <Spinner size="lg" />
      </div>
    );
  }

  const saving = creating || updating;

  return (
    <div className="product-form">
      <div className="product-form__header">
        <Button variant="ghost" onClick={() => navigate('/products')}>
          &larr; Back to Products
        </Button>
        <h1 className="product-form__title">
          {isEdit ? 'Edit Product' : 'New Product'}
        </h1>
      </div>

      {error && <Alert type="error" onClose={() => setError(null)}>{error}</Alert>}

      <form onSubmit={handleSubmit} className="product-form__form">
        {/* Basic Info */}
        <Card>
          <CardHeader>
            <h2 className="product-form__section-title">Basic Information</h2>
          </CardHeader>
          <CardBody>
            <div className="product-form__grid">
              <Input
                label="Product Name *"
                value={name}
                onChange={(e) => setName(e.target.value)}
                fullWidth
                required
              />
              <Input
                label="Generic Name"
                value={genericName}
                onChange={(e) => setGenericName(e.target.value)}
                fullWidth
              />
              <Input
                label="Manufacturer"
                value={manufacturer}
                onChange={(e) => setManufacturer(e.target.value)}
                fullWidth
              />
              <Input
                label="SKU"
                value={sku}
                onChange={(e) => setSku(e.target.value)}
                fullWidth
              />
              <Input
                label="Barcode"
                value={barcode}
                onChange={(e) => setBarcode(e.target.value)}
                fullWidth
              />
              <Input
                label="HSN Code"
                value={hsnCode}
                onChange={(e) => setHsnCode(e.target.value)}
                fullWidth
              />
              <Select
                label="Drug Schedule"
                options={DRUG_SCHEDULES}
                value={drugSchedule}
                onChange={(e) => setDrugSchedule(e.target.value)}
                fullWidth
              />
              <Select
                label="Category"
                options={categoryOptions}
                value={categoryId}
                onChange={(e) => setCategoryId(e.target.value)}
                fullWidth
              />
              <Select
                label="Unit"
                options={UNITS}
                value={unit}
                onChange={(e) => setUnit(e.target.value)}
                fullWidth
              />
              <Input
                label="Description"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                fullWidth
              />
            </div>
          </CardBody>
        </Card>

        {/* Pricing */}
        <Card>
          <CardHeader>
            <h2 className="product-form__section-title">Pricing</h2>
          </CardHeader>
          <CardBody>
            <div className="product-form__prices">
              {prices.map((row, index) => (
                <Input
                  key={row.priceType}
                  label={`${row.priceType} Price`}
                  type="number"
                  min="0"
                  step="0.01"
                  value={row.price}
                  onChange={(e) => handlePriceChange(index, e.target.value)}
                  placeholder="0.00"
                  fullWidth
                />
              ))}
            </div>
          </CardBody>
        </Card>

        {/* Stock Settings */}
        <Card>
          <CardHeader>
            <h2 className="product-form__section-title">Stock Settings</h2>
          </CardHeader>
          <CardBody>
            <div className="product-form__grid product-form__grid--half">
              <Input
                label="Reorder Level"
                type="number"
                min="0"
                value={reorderLevel}
                onChange={(e) => setReorderLevel(e.target.value)}
                helperText="Alert when stock falls below this level"
                fullWidth
              />
              <Input
                label="Storage Condition"
                value={storageCondition}
                onChange={(e) => setStorageCondition(e.target.value)}
                placeholder="e.g., Store in cool dry place"
                fullWidth
              />
            </div>
          </CardBody>
        </Card>

        {/* Actions */}
        <div className="product-form__actions">
          <Button variant="outline" type="button" onClick={() => navigate('/products')}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" loading={saving}>
            {isEdit ? 'Update Product' : 'Create Product'}
          </Button>
        </div>
      </form>
    </div>
  );
}
