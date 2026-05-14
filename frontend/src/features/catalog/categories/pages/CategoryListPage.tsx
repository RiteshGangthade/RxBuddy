import { useState } from 'react';
import { Card, CardBody, Button, Input, Select } from '../../../../shared/components/ui';
import { DataTable } from '../../../../shared/components/data-display';
import { Alert } from '../../../../shared/components/feedback';
import {
  useGetCategoriesQuery,
  useCreateCategoryMutation,
  useUpdateCategoryMutation,
  useDeleteCategoryMutation,
  type Category,
} from '../categoryApi';
import './CategoryListPage.css';

export default function CategoryListPage() {
  const { data: response, isLoading, error } = useGetCategoriesQuery();
  const [createCategory, { isLoading: creating }] = useCreateCategoryMutation();
  const [updateCategory, { isLoading: updating }] = useUpdateCategoryMutation();
  const [deleteCategory] = useDeleteCategoryMutation();

  const [formError, setFormError] = useState<string | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  // Inline create form
  const [newName, setNewName] = useState('');
  const [newDescription, setNewDescription] = useState('');
  const [newParentId, setNewParentId] = useState('');

  // Inline edit
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editName, setEditName] = useState('');
  const [editDescription, setEditDescription] = useState('');
  const [editParentId, setEditParentId] = useState('');

  const categories = response?.data ?? [];

  const parentOptions = [
    { value: '', label: 'No Parent' },
    ...categories.map((c) => ({ value: String(c.id), label: c.name })),
  ];

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    if (!newName.trim()) {
      setFormError('Category name is required.');
      return;
    }
    try {
      await createCategory({
        name: newName.trim(),
        description: newDescription.trim() || undefined,
        parentId: newParentId ? Number(newParentId) : undefined,
      }).unwrap();
      setNewName('');
      setNewDescription('');
      setNewParentId('');
    } catch {
      setFormError('Failed to create category.');
    }
  };

  const startEdit = (cat: Category) => {
    setEditingId(cat.id);
    setEditName(cat.name);
    setEditDescription(cat.description ?? '');
    setEditParentId(cat.parentId ? String(cat.parentId) : '');
  };

  const handleUpdate = async () => {
    if (!editingId || !editName.trim()) return;
    setFormError(null);
    try {
      await updateCategory({
        id: editingId,
        data: {
          name: editName.trim(),
          description: editDescription.trim() || undefined,
          parentId: editParentId ? Number(editParentId) : null,
        },
      }).unwrap();
      setEditingId(null);
    } catch {
      setFormError('Failed to update category.');
    }
  };

  const handleDelete = async (id: number) => {
    if (!window.confirm('Delete this category?')) return;
    setDeleteError(null);
    try {
      await deleteCategory(id).unwrap();
    } catch {
      setDeleteError('Failed to delete category. It may have products assigned.');
    }
  };

  const columns = [
    {
      key: 'name',
      label: 'Name',
      render: (row: Category) =>
        editingId === row.id ? (
          <Input value={editName} onChange={(e) => setEditName(e.target.value)} fullWidth />
        ) : (
          <span className="category-list__name">{row.name}</span>
        ),
    },
    {
      key: 'description',
      label: 'Description',
      render: (row: Category) =>
        editingId === row.id ? (
          <Input value={editDescription} onChange={(e) => setEditDescription(e.target.value)} fullWidth />
        ) : (
          row.description ?? '-'
        ),
    },
    {
      key: 'parentName',
      label: 'Parent',
      render: (row: Category) =>
        editingId === row.id ? (
          <Select
            options={parentOptions.filter((o) => o.value !== String(row.id))}
            value={editParentId}
            onChange={(e) => setEditParentId(e.target.value)}
          />
        ) : (
          row.parentName ?? '-'
        ),
    },
    {
      key: 'productCount',
      label: 'Products',
      render: (row: Category) => String(row.productCount ?? 0),
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (row: Category) =>
        editingId === row.id ? (
          <div className="category-list__actions">
            <Button variant="primary" size="sm" onClick={handleUpdate} loading={updating}>
              Save
            </Button>
            <Button variant="ghost" size="sm" onClick={() => setEditingId(null)}>
              Cancel
            </Button>
          </div>
        ) : (
          <div className="category-list__actions">
            <Button variant="ghost" size="sm" onClick={() => startEdit(row)}>
              Edit
            </Button>
            <Button variant="ghost" size="sm" onClick={() => handleDelete(row.id)}>
              Delete
            </Button>
          </div>
        ),
    },
  ];

  return (
    <div className="category-list">
      <div className="category-list__header">
        <h1 className="category-list__title">Categories</h1>
      </div>

      {(formError || deleteError) && (
        <Alert
          type="error"
          onClose={() => { setFormError(null); setDeleteError(null); }}
        >
          {formError || deleteError}
        </Alert>
      )}

      {/* Inline Create Form */}
      <Card className="category-list__create-card">
        <CardBody>
          <form onSubmit={handleCreate} className="category-list__create-form">
            <Input
              placeholder="Category name *"
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              fullWidth
            />
            <Input
              placeholder="Description"
              value={newDescription}
              onChange={(e) => setNewDescription(e.target.value)}
              fullWidth
            />
            <Select
              options={parentOptions}
              value={newParentId}
              onChange={(e) => setNewParentId(e.target.value)}
              placeholder="Parent category"
            />
            <Button variant="primary" type="submit" loading={creating}>
              Add
            </Button>
          </form>
        </CardBody>
      </Card>

      {error && <Alert type="error">Failed to load categories.</Alert>}

      <Card>
        <CardBody>
          <DataTable<Record<string, unknown>>
            columns={columns as never}
            data={categories as unknown as Record<string, unknown>[]}
            loading={isLoading}
            emptyMessage="No categories yet. Create one above."
            rowKey={(row) => (row as unknown as Category).id}
          />
        </CardBody>
      </Card>
    </div>
  );
}
