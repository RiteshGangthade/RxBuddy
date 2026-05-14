import { useState, useRef, type ChangeEvent } from 'react';
import { Card, CardBody } from '../../../shared/components/ui/Card';
import { Button } from '../../../shared/components/ui/Button';
import { Alert } from '../../../shared/components/feedback/Alert';
import { API_BASE_URL } from '../../../shared/utils/constants';
import { getAccessToken } from '../../../shared/utils/storage';
import './BulkImportPage.css';

type ImportType = 'products' | 'customers';

interface ImportError {
  row: number;
  message: string;
}

interface ImportResult {
  totalRows: number;
  created: number;
  updated: number;
  failed: number;
  errors: ImportError[];
}

const PRODUCT_CSV_HEADERS = 'name,genericName,manufacturer,barcode,hsnCode,category,drugSchedule,unit,reorderLevel,mrp,purchasePrice,batchNumber,expiryDate,quantity';
const CUSTOMER_CSV_HEADERS = 'name,phone,email,addressLine,city,state,pincode,gender,customerType,allergies,notes';

export default function BulkImportPage() {
  const [activeTab, setActiveTab] = useState<ImportType>('products');
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<ImportResult | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  function handleTabChange(tab: ImportType) {
    setActiveTab(tab);
    setFile(null);
    setResult(null);
    setError(null);
    setMessage(null);
    if (fileInputRef.current) fileInputRef.current.value = '';
  }

  function handleFileChange(e: ChangeEvent<HTMLInputElement>) {
    const selected = e.target.files?.[0];
    if (selected) {
      if (!selected.name.toLowerCase().endsWith('.csv')) {
        setError('Only CSV files are allowed');
        setFile(null);
        return;
      }
      setFile(selected);
      setError(null);
      setResult(null);
      setMessage(null);
    }
  }

  async function handleUpload() {
    if (!file) return;

    setLoading(true);
    setError(null);
    setResult(null);
    setMessage(null);

    try {
      const formData = new FormData();
      formData.append('file', file);

      const token = getAccessToken();
      const endpoint = activeTab === 'products'
        ? `${API_BASE_URL}/v1/bulk-import/products`
        : `${API_BASE_URL}/v1/bulk-import/customers`;

      const response = await fetch(endpoint, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
        },
        body: formData,
      });

      const data = await response.json();

      if (data.success) {
        setResult(data.data);
        setMessage(data.message);
      } else {
        setError(data.message || 'Import failed');
      }
    } catch (err) {
      setError('Network error. Please try again.');
    } finally {
      setLoading(false);
    }
  }

  function downloadSampleCsv() {
    const headers = activeTab === 'products' ? PRODUCT_CSV_HEADERS : CUSTOMER_CSV_HEADERS;
    const sampleRow = activeTab === 'products'
      ? '\nDolo 650,Paracetamol 650mg,Micro Labs,8901234560001,30049099,Analgesics,OTC,STRIP,50,32.00,22.00,DL650-A1,2027-06-30,500'
      : '\nRajesh Kumar,9876543210,rajesh@gmail.com,42 MG Road,Pune,Maharashtra,411001,MALE,REGULAR,Penicillin,Regular customer';

    const blob = new Blob([headers + sampleRow], { type: 'text/csv' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${activeTab}_sample.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="bulk-import">
      <div className="bulk-import__header">
        <h1>Bulk Import</h1>
        <p>Upload CSV files to import products or customers in bulk. Existing records will be updated automatically.</p>
      </div>

      <div className="bulk-import__tabs">
        <button
          className={`bulk-import__tab ${activeTab === 'products' ? 'bulk-import__tab--active' : ''}`}
          onClick={() => handleTabChange('products')}
        >
          Products
        </button>
        <button
          className={`bulk-import__tab ${activeTab === 'customers' ? 'bulk-import__tab--active' : ''}`}
          onClick={() => handleTabChange('customers')}
        >
          Customers
        </button>
      </div>

      <Card className="bulk-import__card">
        <CardBody>
          {/* Instructions */}
          <div className="bulk-import__instructions">
            <h3>
              {activeTab === 'products' ? 'Product Import' : 'Customer Import'}
            </h3>
            <ul>
              {activeTab === 'products' ? (
                <>
                  <li>Upload a CSV with product details — name, generic name, manufacturer, prices, batch info</li>
                  <li><strong>Categories</strong> are auto-created if they don't exist</li>
                  <li><strong>Existing products</strong> (matched by barcode or name+manufacturer) are updated</li>
                  <li>New products are created with stock entries</li>
                  <li>Supported date formats: yyyy-MM-dd, dd-MM-yyyy, dd/MM/yyyy</li>
                </>
              ) : (
                <>
                  <li>Upload a CSV with customer details — name, phone, email, address, etc.</li>
                  <li><strong>Existing customers</strong> (matched by phone number) are updated</li>
                  <li>New customers are created automatically</li>
                  <li>Phone numbers and emails are encrypted for DPDPA compliance</li>
                  <li>Gender: MALE, FEMALE, OTHER | Type: REGULAR, WHOLESALE, VIP</li>
                </>
              )}
            </ul>

            <Button
              variant="outline"
              size="sm"
              onClick={downloadSampleCsv}
            >
              Download Sample CSV
            </Button>
          </div>

          {/* File Upload */}
          <div className="bulk-import__upload">
            <div className="bulk-import__dropzone">
              <input
                ref={fileInputRef}
                type="file"
                accept=".csv"
                onChange={handleFileChange}
                className="bulk-import__file-input"
                id="csv-upload"
              />
              <label htmlFor="csv-upload" className="bulk-import__dropzone-label">
                {file ? (
                  <span className="bulk-import__filename">{file.name} ({(file.size / 1024).toFixed(1)} KB)</span>
                ) : (
                  <span>Click to select a CSV file</span>
                )}
              </label>
            </div>

            <Button
              onClick={handleUpload}
              disabled={!file || loading}
              loading={loading}
              fullWidth
            >
              {loading ? 'Importing...' : `Import ${activeTab === 'products' ? 'Products' : 'Customers'}`}
            </Button>
          </div>

          {/* Status Messages */}
          {error && (
            <Alert type="error" className="bulk-import__alert" onClose={() => setError(null)}>
              {error}
            </Alert>
          )}

          {message && result && (
            <Alert
              type={result.failed === 0 ? 'success' : 'warning'}
              className="bulk-import__alert"
            >
              {message}
            </Alert>
          )}

          {/* Results */}
          {result && (
            <div className="bulk-import__result">
              <div className="bulk-import__stats">
                <div className="bulk-import__stat bulk-import__stat--total">
                  <span className="bulk-import__stat-value">{result.totalRows}</span>
                  <span className="bulk-import__stat-label">Total Rows</span>
                </div>
                <div className="bulk-import__stat bulk-import__stat--created">
                  <span className="bulk-import__stat-value">{result.created}</span>
                  <span className="bulk-import__stat-label">Created</span>
                </div>
                <div className="bulk-import__stat bulk-import__stat--updated">
                  <span className="bulk-import__stat-value">{result.updated}</span>
                  <span className="bulk-import__stat-label">Updated</span>
                </div>
                <div className="bulk-import__stat bulk-import__stat--failed">
                  <span className="bulk-import__stat-value">{result.failed}</span>
                  <span className="bulk-import__stat-label">Failed</span>
                </div>
              </div>

              {result.errors.length > 0 && (
                <div className="bulk-import__errors">
                  <h4>Errors ({result.errors.length})</h4>
                  <div className="bulk-import__errors-list">
                    {result.errors.map((err, i) => (
                      <div key={i} className="bulk-import__error-row">
                        <span className="bulk-import__error-row-num">Row {err.row}</span>
                        <span className="bulk-import__error-msg">{err.message}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}
        </CardBody>
      </Card>

      {/* CSV Column Reference */}
      <Card className="bulk-import__reference">
        <CardBody>
          <h3>CSV Column Reference</h3>
          {activeTab === 'products' ? (
            <table className="bulk-import__ref-table">
              <thead>
                <tr><th>Column</th><th>Required</th><th>Description</th><th>Example</th></tr>
              </thead>
              <tbody>
                <tr><td>name</td><td>Yes</td><td>Product name</td><td>Dolo 650</td></tr>
                <tr><td>genericName</td><td>No</td><td>Generic/salt name</td><td>Paracetamol 650mg</td></tr>
                <tr><td>manufacturer</td><td>No</td><td>Manufacturer</td><td>Micro Labs</td></tr>
                <tr><td>barcode</td><td>No</td><td>Unique barcode (used for matching)</td><td>8901234560001</td></tr>
                <tr><td>hsnCode</td><td>No</td><td>HSN code for GST</td><td>30049099</td></tr>
                <tr><td>category</td><td>No</td><td>Category name (auto-created if new)</td><td>Analgesics</td></tr>
                <tr><td>drugSchedule</td><td>No</td><td>OTC, H, H1, X</td><td>OTC</td></tr>
                <tr><td>unit</td><td>No</td><td>PCS, STRIP, BOTTLE, BOX, TUBE</td><td>STRIP</td></tr>
                <tr><td>reorderLevel</td><td>No</td><td>Low stock alert threshold</td><td>50</td></tr>
                <tr><td>mrp</td><td>No</td><td>Maximum Retail Price</td><td>32.00</td></tr>
                <tr><td>purchasePrice</td><td>No</td><td>Purchase/cost price</td><td>22.00</td></tr>
                <tr><td>batchNumber</td><td>No</td><td>Batch/lot number</td><td>DL650-A1</td></tr>
                <tr><td>expiryDate</td><td>No</td><td>Expiry date</td><td>2027-06-30</td></tr>
                <tr><td>quantity</td><td>No</td><td>Stock quantity</td><td>500</td></tr>
              </tbody>
            </table>
          ) : (
            <table className="bulk-import__ref-table">
              <thead>
                <tr><th>Column</th><th>Required</th><th>Description</th><th>Example</th></tr>
              </thead>
              <tbody>
                <tr><td>name</td><td>Yes</td><td>Customer name</td><td>Rajesh Kumar</td></tr>
                <tr><td>phone</td><td>Yes</td><td>10-digit phone (used for matching)</td><td>9876543210</td></tr>
                <tr><td>email</td><td>No</td><td>Email address</td><td>rajesh@gmail.com</td></tr>
                <tr><td>addressLine</td><td>No</td><td>Street address</td><td>42 MG Road</td></tr>
                <tr><td>city</td><td>No</td><td>City</td><td>Pune</td></tr>
                <tr><td>state</td><td>No</td><td>State</td><td>Maharashtra</td></tr>
                <tr><td>pincode</td><td>No</td><td>PIN code</td><td>411001</td></tr>
                <tr><td>gender</td><td>No</td><td>MALE, FEMALE, OTHER</td><td>MALE</td></tr>
                <tr><td>customerType</td><td>No</td><td>REGULAR, WHOLESALE, VIP</td><td>REGULAR</td></tr>
                <tr><td>allergies</td><td>No</td><td>Known drug allergies</td><td>Penicillin</td></tr>
                <tr><td>notes</td><td>No</td><td>Additional notes</td><td>Regular customer</td></tr>
              </tbody>
            </table>
          )}
        </CardBody>
      </Card>
    </div>
  );
}
