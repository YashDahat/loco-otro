import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Pencil, Trash2 } from 'lucide-react';
import type { ColDef } from 'ag-grid-community';
import { AdminDataGrid } from '@/components/admin/AdminDataGrid';
import { type RowAction } from '@/components/admin/RowActionsCell';
import { BulkUploadDialog } from '@/components/admin/BulkUploadDialog';
import { StepperSheet, type WizardStep } from '@/components/admin/StepperSheet';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { Textarea } from '@/components/ui/textarea';
import { withToast } from '@/lib/apiToast';
import { siteService } from '@/services/siteService';

export type Row = Record<string, unknown>;
export interface FieldDef {
  key: string;
  rowKey?: string; // field name in the GET response when it differs from the request key
  label: string;
  type: 'text' | 'textarea' | 'number' | 'bool' | 'date' | 'select' | 'tags';
  options?: string[];
  required?: boolean;
  defaultValue?: unknown;
}

interface Props {
  title: string;
  path: string;
  fields: FieldDef[];
  columns: ColDef<Row>[];
  csvColumns: string[];
  csvSample: string[];
  idOf?: (row: Row) => number | string;
  allowCreate?: boolean;
  description?: string;
}

const emptyForm = (fields: FieldDef[]): Row =>
  Object.fromEntries(fields.map((f) => [f.key, f.defaultValue ?? (f.type === 'bool' ? false : f.type === 'tags' ? '' : '')]));

const toForm = (fields: FieldDef[], row: Row): Row =>
  Object.fromEntries(fields.map((f) => {
    const v = row[f.rowKey ?? f.key];
    if (f.type === 'tags') return [f.key, Array.isArray(v) ? v.join(', ') : ''];
    if (f.type === 'bool') return [f.key, v === true];
    return [f.key, v == null ? '' : v];
  }));

const toBody = (fields: FieldDef[], form: Row): Row =>
  Object.fromEntries(fields.map((f) => {
    const v = form[f.key];
    if (f.type === 'number') return [f.key, v === '' || v == null ? null : Number(v)];
    if (f.type === 'bool') return [f.key, v === true];
    if (f.type === 'tags') return [f.key, String(v ?? '').split(',').map((s) => s.trim()).filter(Boolean)];
    const s = String(v ?? '').trim();
    return [f.key, s === '' && !f.required ? null : s];
  }));

/** One admin entity: AdminDataGrid + BulkUploadDialog + create/edit sheet + delete, over /api/v1/admin/<path>. */
export default function ResourcePanel({ title, path, fields, columns, csvColumns, csvSample, idOf, allowCreate = true, description }: Props) {
  const qc = useQueryClient();
  const { data, isLoading } = useQuery({ queryKey: ['admin-site', path], queryFn: () => siteService.adminList<Row>(path) });
  const [form, setForm] = useState<Row | null>(null);
  const [editId, setEditId] = useState<number | string | null>(null);
  const [toDelete, setToDelete] = useState<Row | null>(null);
  const idFn = idOf ?? ((r: Row) => r.id as number);

  const refresh = () => qc.invalidateQueries({ queryKey: ['admin-site', path] });
  const save = useMutation({
    mutationFn: () => {
      const body = toBody(fields, form as Row);
      return editId == null
        ? withToast(siteService.adminCreate(path, body), 'Created')
        : withToast(siteService.adminUpdate(path, editId, body), 'Saved');
    },
    onSuccess: () => { setForm(null); void refresh(); },
  });
  const remove = useMutation({
    mutationFn: (row: Row) => withToast(siteService.adminDelete(path, idFn(row)), 'Deleted'),
    onSuccess: () => { setToDelete(null); void refresh(); },
  });

  const patch = (k: string, v: unknown) => setForm((f) => (f ? { ...f, [k]: v } : f));
  const canSave = !!form && fields.every((f) => !f.required || String(form[f.key] ?? '').trim() !== '');

  const steps: WizardStep[] = form ? [{
    id: 'details',
    title: 'Details',
    complete: canSave,
    error: !canSave,
    content: (
      <>
        {fields.map((f) => (
          <div key={f.key} className="grid gap-2">
            {f.type === 'bool' ? (
              <div className="flex items-center justify-between">
                <Label htmlFor={`f-${f.key}`}>{f.label}</Label>
                <Switch id={`f-${f.key}`} checked={form[f.key] === true} onCheckedChange={(v) => patch(f.key, v)} />
              </div>
            ) : (
              <>
                <Label htmlFor={`f-${f.key}`}>{f.label}{f.required ? ' *' : ''}</Label>
                {f.type === 'textarea' ? (
                  <Textarea id={`f-${f.key}`} value={String(form[f.key] ?? '')} onChange={(e) => patch(f.key, e.target.value)} />
                ) : f.type === 'select' ? (
                  <select id={`f-${f.key}`} className="h-10 rounded-md border border-input bg-background px-3 text-sm" value={String(form[f.key] ?? '')} onChange={(e) => patch(f.key, e.target.value)}>
                    {!f.required && <option value="">None</option>}
                    {(f.options ?? []).map((o) => <option key={o} value={o}>{o}</option>)}
                  </select>
                ) : (
                  <Input id={`f-${f.key}`} type={f.type === 'number' ? 'number' : f.type === 'date' ? 'date' : 'text'} placeholder={f.type === 'tags' ? 'comma separated' : undefined} value={String(form[f.key] ?? '')} onChange={(e) => patch(f.key, e.target.value)} />
                )}
              </>
            )}
          </div>
        ))}
      </>
    ),
  }] : [];

  const actions: RowAction<Row>[] = [
    { label: 'Edit', icon: Pencil, onClick: (row) => { setEditId(idFn(row)); setForm(toForm(fields, row)); } },
    { label: 'Delete', icon: Trash2, danger: true, onClick: (row) => setToDelete(row) },
  ];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 className="text-xl font-bold">{title}</h2>
          {description && <p className="text-sm text-muted-foreground">{description}</p>}
        </div>
        <div className="flex gap-2">
          <BulkUploadDialog
            title={`Bulk upload ${title.toLowerCase()}`}
            columns={csvColumns}
            sampleRow={csvSample}
            templateName={`${path.replace('/', '-')}-template.csv`}
            onUpload={async (file) => { const r = await siteService.adminBulk(path, file); void refresh(); return r; }}
          />
          {allowCreate && <Button onClick={() => { setEditId(null); setForm(emptyForm(fields)); }}>New</Button>}
        </div>
      </div>
      {isLoading ? <p className="text-sm text-muted-foreground">Loading…</p> : (
        <AdminDataGrid<Row> rowData={data ?? []} columnDefs={columns} actions={actions} emptyMessage={`No ${title.toLowerCase()} yet.`} testId={`admin-${path.replace('/', '-')}-grid`} />
      )}
      <StepperSheet
        open={form != null}
        onOpenChange={(n) => !n && setForm(null)}
        title={editId == null ? `New ${title.toLowerCase()}` : `Edit ${title.toLowerCase()}`}
        steps={steps}
        canSave={canSave}
        saving={save.isPending}
        onSave={() => save.mutate()}
      />
      <ConfirmDialog
        open={toDelete != null}
        onOpenChange={() => setToDelete(null)}
        title={`Delete this ${title.toLowerCase()} entry?`}
        description="This cannot be undone."
        confirmLabel="Delete"
        pendingLabel="Deleting…"
        pending={remove.isPending}
        destructive
        onConfirm={() => toDelete && remove.mutate(toDelete)}
      />
    </div>
  );
}
